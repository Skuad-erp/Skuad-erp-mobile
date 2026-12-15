package com.webapp.skuad.domain.model


enum class Role {
    ADMIN, HQ_MANAGER, HQ_STAFF, BRANCH_MANAGER, BRANCH_STAFF;

    companion object {
        fun from(value: String): Role? = entries.firstOrNull() { it.name == value }
    }
}

