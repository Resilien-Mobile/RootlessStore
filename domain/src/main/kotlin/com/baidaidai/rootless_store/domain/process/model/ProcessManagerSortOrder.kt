package com.baidaidai.rootless_store.domain.process.model

/**
 * 定义进程列表支持的排序方式。
 *
 * @since 2026-12-04
 * @lastModified 2026-12-04
 */
enum class ProcessManagerSortOrder {

    Default,
    PidAscending,
    PidDescending,
    NameAscending,
    NameDescending

}
