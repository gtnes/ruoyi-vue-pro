package cn.iocoder.yudao.module.pay.gtnes.dal.mysql.vip;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip.GtnesVipMemberDO;
import org.apache.ibatis.annotations.Mapper;

/** 会员权益 Mapper */
@Mapper
public interface GtnesVipMemberMapper extends BaseMapperX<GtnesVipMemberDO> {

    default GtnesVipMemberDO selectByDeviceFingerprint(String deviceFingerprint) {
        return selectOne(new LambdaQueryWrapperX<GtnesVipMemberDO>()
                .eq(GtnesVipMemberDO::getDeviceFingerprint, deviceFingerprint));
    }

}
