package cn.iocoder.yudao.module.pay.gtnes.controller.admin.vip.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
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

}
