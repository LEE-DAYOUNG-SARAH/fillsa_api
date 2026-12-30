package com.fillsa.service.push

import org.springframework.data.jpa.repository.JpaRepository

interface PushHistoryRepository : JpaRepository<PushHistory, Long>

interface PushHistoryDetailRepository : JpaRepository<PushHistoryDetail, Long>
