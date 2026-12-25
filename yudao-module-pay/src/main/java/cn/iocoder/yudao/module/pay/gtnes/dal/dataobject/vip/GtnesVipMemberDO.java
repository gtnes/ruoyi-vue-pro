package cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 会员权益 DO
 *
 * 按设备指纹唯一，记录当前生效的会员套餐、次数与到期时间。
 */
@TableName("infra_gtnes_vip_member")
@KeySequence("infra_gtnes_vip_member_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GtnesVipMemberDO extends TenantBaseDO {

    /** 编号 */
    @TableId
    private Long id;

    /** 设备指纹（与软件名称联合唯一） */
    private String deviceFingerprint;

    /** 软件名称 */
    private String appName;

    /** 软件类别 */
    private Integer appType;

    /** 套餐编号 */
    private Long packageId;

    /** 套餐名称 */
    private String packageName;

    /** 总次数；-1 表示不限次数 */
    private Integer totalQuota;

    /** 已用次数 */
    private Integer usedQuota;

    /** 次数版本号；后台手动补次/重置时 +1，客户端据此以云端为准覆盖本地计数 */
    private Integer quotaVersion;

    /** 备注（管理后台维护，仅后台可见） */
    private String remark;

    /** 会员到期时间 */
    private LocalDateTime expireTime;

    /** 最近一次开通的支付单编号 */
    private Long payOrderId;

}
