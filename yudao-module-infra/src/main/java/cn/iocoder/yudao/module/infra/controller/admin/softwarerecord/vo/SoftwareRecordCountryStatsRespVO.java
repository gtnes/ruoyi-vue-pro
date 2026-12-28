package cn.iocoder.yudao.module.infra.controller.admin.softwarerecord.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 软件使用记录国家分布统计 VO
 * <p>
 * 按 IP 归属地的国家部分（第一个空格前的内容）分组统计的设备数
 *
 * @author gtnes
 */
@Schema(description = "软件使用记录国家分布统计 VO")
public class SoftwareRecordCountryStatsRespVO {

    /**
     * 国家/地区名称，取 ip 归属地第一个空格前的内容，如「中国」「美国」
     */
    @Schema(description = "国家/地区名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "中国")
    private String country;

    /**
     * 记录条数
     */
    @Schema(description = "记录条数", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    private Long count;

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public Long getCount() {
        return count;
    }

    public void setCount(Long count) {
        this.count = count;
    }
}
