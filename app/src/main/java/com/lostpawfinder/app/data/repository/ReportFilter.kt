package com.lostpawfinder.app.data.repository

import com.lostpawfinder.app.data.local.PetReportEntity
import com.lostpawfinder.app.data.local.ReportStatus
import com.lostpawfinder.app.util.GeoUtils

enum class ReportSort { NEWEST, NEAREST }

data class ReportFilterCriteria(
    val query: String = "",
    val reportType: String? = null, // null = All, MISSING, FOUND, REUNITED
    val animalType: String? = null, // null = All, Dog, Cat, Bird, Other
    val maxDistanceKm: Int? = null,
    val sort: ReportSort = ReportSort.NEWEST
)

object ReportFilter {
    fun apply(
        reports: List<PetReportEntity>,
        criteria: ReportFilterCriteria,
        userLat: Double,
        userLon: Double
    ): List<PetReportEntity> {
        val q = criteria.query.trim().lowercase()
        val filtered = reports.filter { report ->
            val matchesQuery = q.isEmpty() ||
                report.petName.lowercase().contains(q) ||
                report.breed.lowercase().contains(q) ||
                report.animalType.lowercase().contains(q) ||
                report.colour.lowercase().contains(q) ||
                report.markings.lowercase().contains(q) ||
                report.locationLabel.lowercase().contains(q) ||
                report.description.lowercase().contains(q)

            val matchesType = when (criteria.reportType) {
                null, "ALL" -> true
                ReportStatus.REUNITED -> report.status == ReportStatus.REUNITED
                else -> report.reportType == criteria.reportType && report.status == ReportStatus.ACTIVE
            }

            val matchesAnimal = when (criteria.animalType) {
                null, "All" -> true
                "Other" -> report.animalType.lowercase() !in setOf("dog", "cat", "bird")
                else -> report.animalType.equals(criteria.animalType, ignoreCase = true)
            }

            val matchesDistance = if (criteria.maxDistanceKm == null) {
                true
            } else {
                GeoUtils.distanceKm(userLat, userLon, report.latitude, report.longitude) <= criteria.maxDistanceKm
            }

            matchesQuery && matchesType && matchesAnimal && matchesDistance
        }

        return when (criteria.sort) {
            ReportSort.NEWEST -> filtered.sortedByDescending { it.createdAt }
            ReportSort.NEAREST -> filtered.sortedBy {
                GeoUtils.distanceKm(userLat, userLon, it.latitude, it.longitude)
            }
        }
    }
}
