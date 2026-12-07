import { onCall, HttpsError } from "firebase-functions/v2/https";
import { initializeApp } from "firebase-admin/app";
import { getFirestore } from "firebase-admin/firestore";
import { getStorage } from "firebase-admin/storage";
import { getAuth } from "firebase-admin/auth";
import crypto from "node:crypto";

initializeApp();
const db = getFirestore();

/**
 * Verifies Razorpay HMAC-SHA256 payment signature on the backend and grants digital entitlements.
 * Requires RAZORPAY_KEY_SECRET configured via Firebase Functions secrets.
 */
export const verifyRazorpayPayment = onCall({ secrets: ["RAZORPAY_KEY_SECRET"] }, async (req) => {
  if (!req.auth) throw new HttpsError("unauthenticated", "Login required.");
  const { orderId, razorpayOrderId, razorpayPaymentId, razorpaySignature } = req.data as {
    orderId: string;
    razorpayOrderId: string;
    razorpayPaymentId: string;
    razorpaySignature: string;
  };

  const secret = process.env.RAZORPAY_KEY_SECRET;
  if (!secret) throw new HttpsError("failed-precondition", "RAZORPAY_KEY_SECRET not configured.");

  const expected = crypto
    .createHmac("sha256", secret)
    .update(`${razorpayOrderId}|${razorpayPaymentId}`)
    .digest("hex");

  if (expected !== razorpaySignature) {
    throw new HttpsError("permission-denied", "Invalid Razorpay payment signature.");
  }

  const orderRef = db.collection("orders").doc(orderId);
  const snap = await orderRef.get();
  if (!snap.exists) throw new HttpsError("not-found", "Order not found.");
  const order = snap.data()!;
  if (order.userId !== req.auth.uid) throw new HttpsError("permission-denied", "Order owner mismatch.");

  const batch = db.batch();
  batch.update(orderRef, { paymentStatus: "PAID", razorpayPaymentId, verifiedAtMs: Date.now() });
  for (const productId of (order.productIds as string[])) {
    const entRef = db.collection("entitlements").doc(req.auth.uid).collection("items").doc(productId);
    batch.set(entRef, { productId, orderId, grantedAtMs: Date.now() });
  }
  await batch.commit();
  return { verified: true, orderId };
});

/**
 * Generates a 15-minute signed URL for private paid PDFs or video lectures after verifying entitlement.
 */
export const getSignedContentUrl = onCall(async (req) => {
  if (!req.auth) throw new HttpsError("unauthenticated", "Login required.");
  const { productId, storagePath } = req.data as { productId: string; storagePath: string };
  const isOwner = req.auth.token.role === "OWNER";

  if (!isOwner) {
    const ent = await db.collection("entitlements").doc(req.auth.uid).collection("items").doc(productId).get();
    if (!ent.exists) throw new HttpsError("permission-denied", "Purchase required to access this content.");
  }

  const [signedUrl] = await getStorage().bucket().file(storagePath).getSignedUrl({
    action: "read",
    expires: Date.now() + 15 * 60 * 1000,
  });
  return { signedUrl };
});

/**
 * Assigns verified OWNER or CREATOR role custom claim (callable only by existing OWNER).
 */
export const setUserRoleClaim = onCall(async (req) => {
  if (!req.auth || req.auth.token.role !== "OWNER") {
    throw new HttpsError("permission-denied", "Only verified OWNER accounts may assign roles.");
  }
  const { targetUid, role } = req.data as { targetUid: string; role: "STUDENT" | "CREATOR" | "OWNER" };
  await getAuth().setCustomUserClaims(targetUid, { role });
  await db.collection("users").doc(targetUid).set({ role }, { merge: true });
  return { ok: true, targetUid, role };
});
