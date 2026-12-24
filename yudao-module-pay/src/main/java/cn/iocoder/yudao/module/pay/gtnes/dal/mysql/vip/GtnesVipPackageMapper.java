package cn.iocoder.yudao.module.pay.gtnes.dal.mysql.vip;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip.GtnesVipPackageDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/** 会员套餐 Mapper */
@Mapper
public interface GtnesVipPackageMapper extends BaseMapperX<GtnesVipPackageDO> {

    /** 查询指定分类下全部启用的套餐（按排序升序） */
    default List<GtnesVipPackageDO> selectListEnabled(String category) {
        return selectList(new LambdaQueryWrapperX<GtnesVipPackageDO>()
                .eq(GtnesVipPackageDO::getStatus, 0)
                .eq(GtnesVipPackageDO::getCategory, category)
                .orderByAsc(GtnesVipPackageDO::getSort)
                .orderByAsc(GtnesVipPackageDO::getId));
    }

}
