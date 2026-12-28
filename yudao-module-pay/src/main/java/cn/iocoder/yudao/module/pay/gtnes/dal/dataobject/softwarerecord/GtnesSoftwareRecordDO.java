package cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.softwarerecord;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 软件使用记录 DO（只读，供会员管理补充 IP / 软件平台使用）
 *
 * 表由 infra 模块维护（infra_gtnes_software_record），按 device_fingerprint + app_type 唯一存储（同一设备每个软件类别各一条）；
 * 为避免 pay 模块对 infra 模块的编译依赖，此处仅映射会员管理所需的最小字段。
 */
@TableName("infra_gtnes_software_record")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class GtnesSoftwareRecordDO extends BaseDO {

    /**
     * 编号
     */
    @TableId
    private Long id;
    /**
     * 设备指纹
     */
    private String deviceFingerprint;
    /**
     * 软件类别 1=9GridTools, 2=Documentlayout
     */
    private Integer appType;
    /**
     * IP地址
     */
    private String ip;
    /**
     * 软件平台: 1=win, 3=macOS, 5=Linux
     */
    private Integer platform;

}
