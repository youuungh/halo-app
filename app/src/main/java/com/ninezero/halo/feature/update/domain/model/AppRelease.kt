package com.ninezero.halo.feature.update.domain.model

data class AppRelease(
    val version: String,
    val notes: List<String>,
    val apkUrl: String,
    val apkSize: Long
)
