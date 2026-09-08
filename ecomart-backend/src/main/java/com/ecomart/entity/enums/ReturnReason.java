package com.ecomart.entity.enums;

/**
 * Danh mục lý do trả hàng.
 * PROVISIONAL — chờ PO chốt danh sách canonical (doc 08 §10.1). Khi chốt,
 * chỉ thêm/bớt giá trị qua migration versioned và cập nhật validation/UI.
 * OTHER bắt buộc có description (RET-06).
 */
public enum ReturnReason {
    WRONG_ITEM,
    DAMAGED,
    DEFECTIVE,
    NOT_AS_DESCRIBED,
    CHANGE_MIND,
    OTHER
}