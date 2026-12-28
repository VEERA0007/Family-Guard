package com.familyguard.child.net

data class PairRequest(val code: String)
data class PairResponse(val deviceToken: String, val childId: String, val childName: String)

data class ConfigResponse(
    val limits: ScreenTimeLimits,
    val appRules: List<AppRule>,
    val websiteRules: List<WebsiteRule>,
    val geofences: List<Geofence>
)

data class ScreenTimeLimits(
    val daily_limit_minutes: Int,
    val bedtime_start: String,
    val bedtime_end: String,
    val instant_block: Int
)

data class AppRule(val package_name: String, val blocked: Int, val daily_limit_minutes: Int?)
data class WebsiteRule(val domain: String, val blocked: Int)
data class Geofence(val id: String, val name: String, val latitude: Double, val longitude: Double, val radius_meters: Int)

data class InstalledAppDto(val packageName: String, val appLabel: String)
data class ReportInstalledAppsRequest(val apps: List<InstalledAppDto>)

data class UsageDto(val packageName: String, val minutes: Int)
data class ReportUsageRequest(val date: String, val usage: List<UsageDto>)

data class ReportLocationRequest(val latitude: Double, val longitude: Double, val accuracy: Float?)

data class BrowsingVisitDto(val url: String, val title: String?, val visitedAt: Long)
data class ReportBrowsingRequest(val visits: List<BrowsingVisitDto>)

data class OkResponse(val ok: Boolean)
