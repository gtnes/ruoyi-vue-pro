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

    /** 退款金额，单位：分 */
    private Integer refundPrice;

    /** 退款成功时间 */
    private LocalDateTime refundTime;

    /** 支付渠道编码，如 wx_native */
    private String payChannel;

    /** 订单状态：0=待支付，10=已支付，20=已退款，30=已关闭 */
    private Integer status;

    /** 支付成功时间 */
    private LocalDateTime payTime;

    /** 订单过期时间 */
    private LocalDateTime expireTime;

}
