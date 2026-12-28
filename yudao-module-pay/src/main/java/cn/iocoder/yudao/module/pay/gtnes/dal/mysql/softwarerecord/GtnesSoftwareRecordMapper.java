package cn.iocoder.yudao.module.pay.gtnes.dal.mysql.softwarerecord;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.softwarerecord.GtnesSoftwareRecordDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.List;

/**
 * 软件使用记录 Mapper（只读，供会员管理补充 IP / 软件平台使用）
 */
@Mapper
public interface GtnesSoftwareRecordMapper extends BaseMapperX<GtnesSoftwareRecordDO> {

    /** 按设备指纹集合批量查询（表按 设备指纹+appType 唯一，每指纹每个软件类别至多一条） */
    default List<GtnesSoftwareRecordDO> selectByFingerprints(Collection<String> fingerprints) {
        return selectList(new LambdaQueryWrapperX<GtnesSoftwareRecordDO>()
                .in(GtnesSoftwareRecordDO::getDeviceFingerprint, fingerprints));
    }

}
