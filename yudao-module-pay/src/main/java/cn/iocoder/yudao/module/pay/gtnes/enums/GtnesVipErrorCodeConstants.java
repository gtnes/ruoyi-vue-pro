package cn.iocoder.yudao.module.pay.gtnes.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * 会员通用功能错误码（1-007-910-xxx）
 */
public interface GtnesVipErrorCodeConstants {

    ErrorCode VIP_PACKAGE_NOT_FOUND = new ErrorCode(1_007_910_000, "会员套餐不存在或已停用");
    ErrorCode VIP_ORDER_NOT_FOUND = new ErrorCode(1_007_910_001, "会员订单不存在");
    ErrorCode VIP_ORDER_PAY_ORDER_ID_NOT_MATCH = new ErrorCode(1_007_910_002, "会员订单支付单编号不匹配");
    ErrorCode VIP_ORDER_PAY_PRICE_NOT_MATCH = new ErrorCode(1_007_910_003, "会员订单支付金额不匹配");
    ErrorCode VIP_ORDER_PAY_STATUS_NOT_SUCCESS = new ErrorCode(1_007_910_004, "会员订单支付状态不是成功");
    ErrorCode VIP_ORDER_CREATE_FAIL = new ErrorCode(1_007_910_005, "创建支付单失败，请稍后重试");
    ErrorCode VIP_QUOTA_ADJUST_PARAM_INVALID = new ErrorCode(1_007_910_006, "次数调整参数不正确");
    ErrorCode VIP_ORDER_REFUND_FAIL_NOT_SUCCESS = new ErrorCode(1_007_910_007, "会员订单未支付成功，无法退款");
    ErrorCode VIP_ORDER_REFUND_FAIL_REFUNDED = new ErrorCode(1_007_910_008, "会员订单已发起过退款，请勿重复操作");
    ErrorCode VIP_ORDER_REFUND_FAIL_REFUND_ORDER_ID_ERROR = new ErrorCode(1_007_910_009, "会员订单退款单编号不匹配");
    ErrorCode VIP_ORDER_REFUND_FAIL_REFUND_NOT_FOUND = new ErrorCode(1_007_910_010, "支付退款单不存在");
    ErrorCode VIP_ORDER_REFUND_FAIL_REFUND_NOT_SUCCESS = new ErrorCode(1_007_910_011, "支付退款单未退款成功");

}
