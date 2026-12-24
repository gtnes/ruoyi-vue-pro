package cn.iocoder.yudao.module.pay.gtnes.dal.mysql.vip;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip.GtnesVipOrderDO;
import org.apache.ibatis.annotations.Mapper;

/** 会员订单 Mapper */
@Mapper
public interface GtnesVipOrderMapper extends BaseMapperX<GtnesVipOrderDO> {

    default GtnesVipOrderDO selectByMerchantOrderId(String merchantOrderId) {
        return selectOne(new LambdaQueryWrapperX<GtnesVipOrderDO>()
                .eq(GtnesVipOrderDO::getMerchantOrderId, merchantOrderId));
    }

}
