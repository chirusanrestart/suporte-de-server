package br.com.chirusanrestart.suportedserver.data

enum class TaskStatus {
    QUEUED, SCHEDULED, RUNNING, PAUSED, COMPLETED, FAILED, CANCELED
}

enum class TaskKind {
    PERSONAL_DOWNLOAD, VOLUNTEER_PROCESSING
}
