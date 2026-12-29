package com.example.minicraft.cloud

/**
 * Decoupled Cloud Gaming architecture for future online streaming support.
 * STATUS: UNDER DEVELOPMENT — LOCKED. No live network connections or mock streams exist.
 */
enum class CloudFeatureStatus {
    LOCKED_UNDER_DEVELOPMENT,
    MAINTENANCE,
    AVAILABLE,
}

data class CloudRegion(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val available: Boolean = false,
)

data class CloudAuthState(
    val isAuthenticated: Boolean = false,
    val accountLabel: String? = null,
    val provider: String = "Pending OAuth2 Provider",
)

data class CloudSessionDescriptor(
    val sessionId: String? = null,
    val regionId: String? = null,
    val allocatedNode: String? = null,
    val active: Boolean = false,
)

interface CloudAuthContract {
    fun currentAuth(): CloudAuthState
    fun requestSignIn(): Result<CloudAuthState>
    fun signOut()
}

interface CloudSessionContract {
    fun listRegions(): List<CloudRegion>
    fun requestSession(regionId: String): Result<CloudSessionDescriptor>
    fun terminateSession()
}

class LockedCloudGamingGateway : CloudAuthContract, CloudSessionContract {
    val status: CloudFeatureStatus = CloudFeatureStatus.LOCKED_UNDER_DEVELOPMENT
    val isEnabled: Boolean = false

    override fun currentAuth(): CloudAuthState = CloudAuthState()

    override fun requestSignIn(): Result<CloudAuthState> =
        Result.failure(UnsupportedOperationException("Cloud Gaming authentication is locked (under development)."))

    override fun signOut() {
        // No-op while locked
    }

    override fun listRegions(): List<CloudRegion> = listOf(
        CloudRegion("me-central", "الشرق الأوسط (قريباً)", "Middle East (Soon)", false),
        CloudRegion("eu-west", "أوروبا (قريباً)", "Europe (Soon)", false),
        CloudRegion("us-east", "أمريكا (قريباً)", "North America (Soon)", false),
        CloudRegion("ap-south", "آسيا (قريباً)", "Asia (Soon)", false),
    )

    override fun requestSession(regionId: String): Result<CloudSessionDescriptor> =
        Result.failure(UnsupportedOperationException("Cloud Gaming servers are not live yet."))

    override fun terminateSession() {
        // No-op while locked
    }
}
