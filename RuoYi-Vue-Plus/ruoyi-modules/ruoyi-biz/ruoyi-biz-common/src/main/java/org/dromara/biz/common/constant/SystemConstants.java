package org.dromara.biz.common.constant;

/**
 * 系统常量
 */
public interface SystemConstants {

    /** 删除标记 - 正常 */
    int NOT_DELETED = 0;

    /** 删除标记 - 已删除 */
    int DELETED = 1;

    /** 状态 - 禁用 */
    int STATUS_DISABLE = 0;

    /** 状态 - 正常 */
    int STATUS_NORMAL = 1;

    /** 根节点ID */
    Long ROOT_ID = 0L;

    /** 默认页码 */
    Long DEFAULT_PAGE_NUM = 1L;

    /** 默认每页数量 */
    Long DEFAULT_PAGE_SIZE = 10L;

    /** 最大每页数量 */
    Long MAX_PAGE_SIZE = 100L;
}
