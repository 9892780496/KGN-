package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.local.OrderEntity
import com.example.data.local.OrderItemEntity
import com.example.data.local.ProductEntity
import com.example.data.local.ServiceRequestEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before syncing.")
    }

    fun isVerifiedOwner(user: FirebaseUser? = auth.currentUser): Boolean {
        return user != null &&
            user.isEmailVerified &&
            user.email.equals(OWNER_EMAIL, ignoreCase = true)
    }

    fun observeCatalogProducts(): Flow<List<ProductEntity>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(PRODUCTS_COLLECTION)
                .whereEqualTo("catalogPublic", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudProduct::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toProductEntity() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, PRODUCTS_COLLECTION)
                    }
                    throw error
                }
        )
    }

    suspend fun seedCatalogIfEmpty(products: List<ProductEntity>): Result<Int> {
        return try {
            val uid = requireUserId()
            if (!isVerifiedOwner()) return Result.success(0)
            val existing = db.collection(PRODUCTS_COLLECTION)
                .whereEqualTo("catalogPublic", true)
                .limit(1)
                .get()
                .await()
            if (!existing.isEmpty) return Result.success(0)

            var uploaded = 0
            for (product in products) {
                val docId = sanitizeFirestoreId(product.id)
                val docRef = db.collection(PRODUCTS_COLLECTION).document(docId)
                docRef.set(product.toCloudCreateMap(uid, product.cloudPhotoBase64)).await()
                uploaded++
            }
            Result.success(uploaded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, PRODUCTS_COLLECTION)
            Result.failure(e)
        }
    }

    suspend fun publishProduct(
        product: ProductEntity,
        photoBase64: String?
    ): Result<Unit> {
        val docId = sanitizeFirestoreId(product.id)
        val path = "$PRODUCTS_COLLECTION/$docId"
        return try {
            val uid = requireUserId()
            check(isVerifiedOwner()) { "Sign in with $OWNER_EMAIL to publish live to all customers." }
            val docRef = db.collection(PRODUCTS_COLLECTION).document(docId)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.update(product.toCloudUpdateMap(uid, photoBase64)).await()
            } else {
                docRef.set(product.toCloudCreateMap(uid, photoBase64)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val docId = sanitizeFirestoreId(productId)
        val path = "$PRODUCTS_COLLECTION/$docId"
        return try {
            requireUserId()
            check(isVerifiedOwner()) { "Sign in with $OWNER_EMAIL to delete live products." }
            db.collection(PRODUCTS_COLLECTION).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadOrder(
        order: OrderEntity,
        items: List<OrderItemEntity>
    ): Result<Unit> {
        val docId = sanitizeFirestoreId(order.orderNumber)
        var path = "users/unknown/orders/$docId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/orders/$docId"
            db.collection("users").document(uid)
                .collection("orders").document(docId)
                .set(order.toCloudCreateMap(uid, items))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(orderNumber: String): Result<Unit> {
        val docId = sanitizeFirestoreId(orderNumber)
        var path = "users/unknown/orders/$docId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/orders/$docId"
            db.collection("users").document(uid)
                .collection("orders").document(docId)
                .update(
                    mapOf(
                        "status" to "Cancelled",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadServiceRequest(request: ServiceRequestEntity): Result<Unit> {
        val docId = sanitizeFirestoreId(request.ticketNumber)
        var path = "users/unknown/service_requests/$docId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/service_requests/$docId"
            db.collection("users").document(uid)
                .collection("service_requests").document(docId)
                .set(request.toCloudCreateMap(uid))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val PRODUCTS_COLLECTION = "products"
        const val OWNER_EMAIL = "kgnwatchco100@gmail.com"
    }
}
