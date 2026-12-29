package cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 会员订单 DO
 *
 * 一个会员订单对应一个 pay_order（支付单），通过 merchantOrderId 关联支付回调。
 * 【2026-12-28 改造】支付状态以 pay 模块为唯一事实来源：本表不再冗余保存
 * status / pay_time / refund_time / refund_price / pay_channel 字段，
 * 展示与判断一律通过 payOrderId/refundOrderId 实时关联 pay_order / pay_refund 取值，
 * 彻底避免「支付订单已退款、会员订单仍显示支付成功」的两层状态不一致问题。
 * 恢复方式：还原下方被注释的字段并还原 GtnesVipServiceImpl 中对应的写回逻辑。
 */
@TableName("infra_gtnes_vip_order")
@KeySequence("infra_gtnes_vip_order_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GtnesVipOrderDO extends TenantBaseDO {

    /** 订单编号 */
    @TableId
    private Long id;

    /** 商户订单编号（业务侧唯一） */
    private String merchantOrderId;

    /** 设备指纹（桌面端以设备为会员主体，无需登录） */
    private String deviceFingerprint;

    /** 软件名称 */
    private String appName;

    /** 软件类别 */
    private Integer appType;

    /** 套餐编号 */
    private Long packageId;

    /** 套餐名称快照 */
    private String packageName;

    /** 支付金额，单位：分 */
    private Integer price;

    /** 可用次数快照；-1 表示不限次数 */
    private Integer quota;

    /** 有效天数快照；-1 表示长期有效 */
    private Integer validDays;

    /** 支付单编号，对应 PayOrderDO.id */
    private Long payOrderId;

    /** 支付退款单编号，对应 PayRefundDO.id；非空表示已发起退款 */
    private Long refundOrderId;

    /**
     * 会员激活时间；NULL 表示尚未激活。
     * 【2026-12-29 修复】会员开通的幂等标记（按订单维度）：激活时原子置位，
     * 不再依赖 pay_order.id 全局单调递增做幂等判断——支付单表数据被清空/回档
     * 导致编号回退时，旧守卫会把新支付误判为旧订单回调重放而跳过开通（钱已付、会员未开通）。
     */
    private LocalDateTime activateTime;

    // 【已停用 2026-12-28】冗余支付状态字段，支付状态/时间统一从 pay_order、pay_refund 实时关联获取
    // 恢复方式：取消注释以下字段，并还原 GtnesVipServiceImpl 中 status/payTime/refundTime/refundPrice 的写回逻辑，
    //          同时在 SQL 脚本中恢复对应列（status/pay_time/refund_time/refund_price/pay_channel）
    // /** 退款金额，单位：分 */
    // private Integer refundPrice;
    // /** 退款成功时间 */
    // private LocalDateTime refundTime;
    // /** 支付渠道编码，如 wx_native */
    // private String payChannel;
    // /** 订单状态：0=待支付，10=已支付，20=已退款，30=已关闭 */
    // private Integer status;
    // /** 支付成功时间 */
    // private LocalDateTime payTime;

    /** 订单过期时间 */
    private LocalDateTime expireTime;

}
