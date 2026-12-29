package cn.iocoder.yudao.module.pay.gtnes.controller.admin.vip.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import javax.validation.constraints.Min;
import java.time.LocalDateTime;

/**
 * 会员通用功能请求 / 响应 VO
 *
 * 桌面端无登录态，统一以 deviceFingerprint（设备指纹）识别会员身份。
 */
public class GtnesVipVO {

    @Schema(description = "会员套餐")
    @Data
    public static class PackageResp {
        @Schema(description = "套餐编号")
        private Long id;
        @Schema(description = "套餐名称")
        private String name;
        @Schema(description = "分类（对应客户端标识）")
        private String category;
        @Schema(description = "价格，单位：分")
        private Integer price;
        @Schema(description = "可用次数；-1 表示不限次数")
        private Integer quota;
        @Schema(description = "有效天数；-1 表示长期有效")
        private Integer validDays;
        @Schema(description = "权益描述")
        private String description;
        @Schema(description = "是否推荐")
        private Boolean recommended;
    }

    @Schema(description = "会员套餐保存请求（管理后台）")
    @Data
    public static class PackageSaveReq {
        @Schema(description = "套餐编号（新增时不传）")
        private Long id;
        @Schema(description = "套餐名称", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "套餐名称不能为空")
        private String name;
        @Schema(description = "分类（对应客户端标识）")
        private String category;
        @Schema(description = "价格，单位：分", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "价格不能为空")
        private Integer price;
        @Schema(description = "可用次数；-1 表示不限次数", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "可用次数不能为空")
        private Integer quota;
        @Schema(description = "有效天数；-1 表示长期有效", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "有效天数不能为空")
        private Integer validDays;
        @Schema(description = "权益描述")
        private String description;
        @Schema(description = "是否推荐")
        private Boolean recommended;
        @Schema(description = "排序，越小越靠前")
        private Integer sort;
        @Schema(description = "开启状态：0=开启，1=禁用")
        private Integer status;
    }

    @Schema(description = "会员状态查询请求")
    @Data
    public static class StatusReq {
        @Schema(description = "设备指纹", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotEmpty(message = "设备指纹不能为空")
        private String deviceFingerprint;
        @Schema(description = "软件名称")
        private String appName;
        @Schema(description = "软件类别")
        private Integer appType;
    }

    @Schema(description = "会员状态响应")
    @Data
    public static class StatusResp {
        @Schema(description = "是否开通有效会员")
        private Boolean isMember;
        @Schema(description = "会员到期时间")
        private LocalDateTime expireTime;
        @Schema(description = "当前套餐名称")
        private String packageName;
        @Schema(description = "总次数；-1 表示不限次数")
        private Integer totalQuota;
        @Schema(description = "已用次数")
        private Integer usedQuota;
        @Schema(description = "剩余次数；-1 表示不限次数")
        private Integer remainingQuota;
        @Schema(description = "次数版本号；大于本地缓存版本时客户端以云端为准覆盖本地计数")
        private Integer quotaVersion;
    }

    @Schema(description = "创建会员订单请求")
    @Data
    public static class OrderCreateReq {
        @Schema(description = "设备指纹", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotEmpty(message = "设备指纹不能为空")
        private String deviceFingerprint;
        @Schema(description = "分类（对应客户端标识）", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "分类不能为空")
        private String category;
        @Schema(description = "套餐编号", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "套餐编号不能为空")
        private Long packageId;
        @Schema(description = "支付渠道编码，默认 wx_native")
        private String payChannel;
        @Schema(description = "软件名称")
        private String appName;
        @Schema(description = "软件类别")
        private Integer appType;
        @Schema(description = "商品标题前缀，与套餐名拼接为「前缀-套餐名」，为空默认「会员」")
        @Size(max = 20, message = "商品标题前缀不能超过 20 个字符")
        private String subjectPrefix;
        @Schema(description = "商品描述（可传设备指纹便于统计），为空默认「会员套餐购买」")
        @Size(max = 128, message = "商品描述不能超过 128 个字符")
        private String body;
    }

    @Schema(description = "创建会员订单响应")
    @Data
    public static class OrderCreateResp {
        @Schema(description = "商户订单编号")
        private String merchantOrderId;
        @Schema(description = "支付单编号")
        private Long payOrderId;
        @Schema(description = "支付渠道编码")
        private String payChannel;
        @Schema(description = "实付金额，单位：分")
        private Integer price;
        @Schema(description = "展示模式，如 qr_code")
        private String displayMode;
        @Schema(description = "展示内容：扫码支付时为 codeUrl")
        private String codeUrl;
        @Schema(description = "支付单过期时间")
        private LocalDateTime expireTime;
    }

    @Schema(description = "会员订单状态查询响应")
    @Data
    public static class OrderStatusResp {
        @Schema(description = "商户订单编号")
        private String merchantOrderId;
        @Schema(description = "订单状态：0=待支付，10=已支付，20=已退款，30=已关闭")
        private Integer status;
        @Schema(description = "是否支付成功")
        private Boolean paid;
        @Schema(description = "是否已开通有效会员")
        private Boolean isMember;
        @Schema(description = "会员到期时间")
        private LocalDateTime expireTime;
    }

    @Schema(description = "桌面端已支付订单列表响应")
    @Data
    public static class ClientOrderResp {
        @Schema(description = "商户订单编号")
        private String merchantOrderId;
        @Schema(description = "套餐名称快照")
        private String packageName;
        @Schema(description = "支付金额，单位：分")
        private Integer price;
        @Schema(description = "可用次数快照；-1 表示不限次数")
        private Integer quota;
        @Schema(description = "有效天数快照；-1 表示长期有效")
        private Integer validDays;
        @Schema(description = "订单状态：10=已支付，20=已退款")
        private Integer status;
        @Schema(description = "支付成功时间")
        private LocalDateTime payTime;
        @Schema(description = "会员到期时间")
        private LocalDateTime expireTime;
    }

    @Schema(description = "消费一次会员次数请求（处理成功后调用）")
    @Data
    public static class QuotaConsumeReq {
        @Schema(description = "设备指纹", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotEmpty(message = "设备指纹不能为空")
        private String deviceFingerprint;
        @Schema(description = "分类（对应客户端标识）")
        private String category;
    }

    @Schema(description = "消费一次会员次数响应")
    @Data
    public static class QuotaConsumeResp {
        @Schema(description = "是否扣减成功")
        private Boolean consumed;
        @Schema(description = "剩余次数；-1 表示不限次数")
        private Integer remainingQuota;
        @Schema(description = "扣减后是否仍为有效会员")
        private Boolean isMember;
    }

    @Schema(description = "同步本地累计已用次数请求（离线扣次后联网上报）")
    @Data
    public static class QuotaSyncReq {
        @Schema(description = "设备指纹", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotEmpty(message = "设备指纹不能为空")
        private String deviceFingerprint;
        @Schema(description = "软件名称（会员身份为 设备指纹 + 软件名称）")
        private String appName;
        @Schema(description = "本地累计已用次数", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "本地累计已用次数不能为空")
        @Min(value = 0, message = "本地累计已用次数不能为负数")
        private Integer usedQuota;
        @Schema(description = "本地授权的次数版本号；低于云端版本时本次上报忽略，避免覆盖后台调整")
        private Integer quotaVersion;
    }

    @Schema(description = "管理后台 PC 软件会员列表查询请求")
    @Data
    public static class MemberPageReqVO {
        @Schema(description = "设备指纹（模糊）")
        private String deviceFingerprint;
        @Schema(description = "套餐名称（模糊）")
        private String packageName;
        @Schema(description = "软件名称（模糊）")
        private String appName;
    }

    @Schema(description = "管理后台 PC 软件会员列表项响应")
    @Data
    public static class MemberRespVO {
        @Schema(description = "会员编号")
        private Long id;
        @Schema(description = "设备指纹")
        private String deviceFingerprint;
        @Schema(description = "最近上报的 IP 地址（来自软件使用记录）")
        private String ip;
        @Schema(description = "软件平台: 1=win, 3=macOS, 5=Linux（来自软件使用记录）")
        private Integer platform;
        @Schema(description = "软件名称")
        private String appName;
        @Schema(description = "软件类别")
        private Integer appType;
        @Schema(description = "套餐编号")
        private Long packageId;
        @Schema(description = "套餐名称")
        private String packageName;
        @Schema(description = "总次数；-1 表示不限次数")
        private Integer totalQuota;
        @Schema(description = "已用次数")
        private Integer usedQuota;
        @Schema(description = "剩余次数；-1 表示不限次数")
        private Integer remainingQuota;
        @Schema(description = "次数版本号")
        private Integer quotaVersion;
        @Schema(description = "备注（管理后台维护）")
        private String remark;
        @Schema(description = "会员到期时间")
        private LocalDateTime expireTime;
        @Schema(description = "是否有效会员（未过期且次数未用尽）")
        private Boolean isMember;
        @Schema(description = "最近一次开通的支付单编号")
        private Long payOrderId;
        @Schema(description = "创建时间")
        private LocalDateTime createTime;
    }

    @Schema(description = "管理后台手动调整 PC 软件会员次数请求")
    @Data
    public static class MemberQuotaAdjustReq {
        @Schema(description = "会员编号", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "会员编号不能为空")
        private Long id;
        @Schema(description = "调整方式：add=补次（总次数+N），reset=重置已用次数为 0", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "调整方式不能为空")
        private String mode;
        @Schema(description = "补次数量（mode=add 时必填，须大于 0）")
        @Min(value = 1, message = "补次数量须大于 0")
        private Integer addCount;
    }

    @Schema(description = "管理后台会员管理请求（总次数/已用次数/到期时间/备注，未传字段不修改）")
    @Data
    public static class MemberManageReq {
        @Schema(description = "会员编号", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "会员编号不能为空")
        private Long id;
        @Schema(description = "总次数；-1 表示不限次数")
        @Min(value = -1, message = "总次数须大于等于 -1")
        private Integer totalQuota;
        @Schema(description = "已用次数")
        @Min(value = 0, message = "已用次数不能为负数")
        private Integer usedQuota;
        @Schema(description = "到期时间（epoch 毫秒）；不传不修改，传 expireTimeCleared=true 时忽略此字段")
        private LocalDateTime expireTime;
        @Schema(description = "是否清空到期时间（true = 恢复为长期有效）")
        private Boolean expireTimeCleared;
        @Schema(description = "备注（仅管理后台可见）")
        private String remark;
    }

    @Schema(description = "管理后台 PC 软件会员订单记录分页查询请求（按设备）")
    @Data
    public static class OrderRecordPageReqVO extends PageParam {
        @Schema(description = "设备指纹", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotEmpty(message = "设备指纹不能为空")
        private String deviceFingerprint;
    }

    @Schema(description = "管理后台 PC 软件会员订单记录统计响应")
    @Data
    public static class OrderRecordStatisticsRespVO {
        @Schema(description = "已支付订单数")
        private Integer paidOrderCount;
        @Schema(description = "已支付总金额，单位：分")
        private Integer paidTotalAmount;
    }

    @Schema(description = "管理后台 PC 软件会员订单记录分页项响应")
    @Data
    public static class OrderRecordRespVO {
        @Schema(description = "订单编号")
        private Long id;
        @Schema(description = "商户订单编号")
        private String merchantOrderId;
        @Schema(description = "设备指纹")
        private String deviceFingerprint;
        @Schema(description = "软件名称")
        private String appName;
        @Schema(description = "软件类别")
        private Integer appType;
        @Schema(description = "套餐名称快照")
        private String packageName;
        @Schema(description = "支付金额，单位：分")
        private Integer price;
        // 【已停用 2026-12-28】payChannel 随会员订单表冗余字段一并去除（支付渠道见 pay_order.channelCode）
        // 恢复方式：还原 GtnesVipOrderDO.payChannel 后还原此字段
        // @Schema(description = "支付渠道编码，如 wx_native")
        // private String payChannel;
        @Schema(description = "订单状态：0=待支付，10=已支付，20=已退款，30=已关闭（实时关联 pay_order.status）")
        private Integer status;
        @Schema(description = "支付单编号")
        private Long payOrderId;
        @Schema(description = "支付退款单编号；非空表示已发起退款")
        private Long refundOrderId;
        @Schema(description = "退款金额，单位：分")
        private Integer refundPrice;
        @Schema(description = "退款成功时间")
        private LocalDateTime refundTime;
        @Schema(description = "支付成功时间")
        private LocalDateTime payTime;
        @Schema(description = "订单过期时间")
        private LocalDateTime expireTime;
        @Schema(description = "下单时间")
        private LocalDateTime createTime;
    }

    @Schema(description = "管理后台发起 PC 软件会员订单退款请求")
    @Data
    public static class OrderRefundReq {
        @Schema(description = "会员订单编号", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "会员订单编号不能为空")
        private Long id;
        @Schema(description = "退款原因，为空默认「管理后台会员订单退款」")
        @Size(max = 128, message = "退款原因不能超过 128 个字符")
        private String reason;
    }

}
