package cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

/**
 * 会员套餐 DO
 *
 * 会员通用功能：套餐价格、可用次数、有效期均由后台配置，客户端只按编号下单。
 */
@TableName("infra_gtnes_vip_package")
@KeySequence("infra_gtnes_vip_package_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GtnesVipPackageDO extends TenantBaseDO {

    /** 套餐编号 */
    @TableId
    private Long id;

    /** 套餐名称 */
    private String name;

    /** 分类（对应客户端标识，如 Documentlayout） */
    private String category;

    /** 价格，单位：分 */
    private Integer price;

    /** 可用次数；-1 表示不限次数 */
    private Integer quota;

    /** 有效天数；-1 表示长期有效 */
    private Integer validDays;

    /** 权益描述（展示给客户端） */
    private String description;

    /** 是否推荐：0=否，1=是 */
    private Boolean recommended;

    /** 排序，越小越靠前 */
    private Integer sort;

    /** 开启状态：0=开启，1=禁用 */
    private Integer status;

}
