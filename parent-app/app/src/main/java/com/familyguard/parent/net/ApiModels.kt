package com.familyguard.parent.net

data class RegisterOrLoginRequest(val email: String, val password: String)
data class AuthResponse(val token: String, val parentId: String)

data class CreateChildRequest(val name: String)
data class ChildDto(val id: String, val name: String, val paired: Int, val created_at: Long)

data class PairingCodeResponse(val code: String, val expiresAt: Long)

data class LimitsDto(
    val daily_limit_minutes: Int,
    val bedtime_start: String,
    val bedtime_end: String,
    val instant_block: Int
)
data class UpdateLimitsRequest(
    val dailyLimitMinutes: Int?,
    val bedtimeStart: String?,
    val bedtimeEnd: String?,
    val instantBlock: Boolean?
)

data class UsageAppDto(val package_name: String, val minutes: Int)
data class UsageResponse(val date: String, val totalMinutes: Int, val apps: List<UsageAppDto>)

data class AppWithRuleDto(
    val package_name: String,
    val app_label: String,
    val first_seen: Long,
    val last_seen: Long,
    val blocked: Int,
    val daily_limit_minutes: Int?
)
data class SetAppRuleRequest(val blocked: Boolean, val dailyLimitMinutes: Int?)

data class LocationDto(val id: String, val latitude: Double, val longitude: Double, val accuracy: Double?, val recorded_at: Long)

data class CreateGeofenceRequest(
    val name: String, val latitude: Double, val longitude: Double,
    val radiusMeters: Int, val alertOnArrive: Boolean, val alertOnLeave: Boolean
)
data class GeofenceDto(
    val id: String, val name: String, val latitude: Double, val longitude: Double,
    val radius_meters: Int, val alert_on_arrive: Int, val alert_on_leave: Int
)

data class BrowsingEntryDto(val id: String, val url: String, val domain: String, val title: String?, val visited_at: Long)

data class SetWebsiteRuleRequest(val domain: String, val blocked: Boolean)
data class WebsiteRuleDto(val id: String, val domain: String, val blocked: Int)

data class AlertDto(val id: String, val type: String, val message: String, val read: Int, val created_at: Long)

data class OkResponse(val ok: Boolean)
