package cn.iocoder.yudao.module.pay.gtnes.dal.mysql.vip;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.pay.gtnes.controller.admin.vip.vo.GtnesVipVO;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip.GtnesVipOrderDO;
import org.apache.ibatis.annotations.Mapper;

/** 会员订单 Mapper */
@Mapper
public interface GtnesVipOrderMapper extends BaseMapperX<GtnesVipOrderDO> {

    default GtnesVipOrderDO selectByMerchantOrderId(String merchantOrderId) {
        return selectOne(new LambdaQueryWrapperX<GtnesVipOrderDO>()
                .eq(GtnesVipOrderDO::getMerchantOrderId, merchantOrderId));
    }

    /** 管理后台分页查询某设备的 PC 软件会员订单记录（最近在前） */
    default PageResult<GtnesVipOrderDO> selectOrderRecordPage(GtnesVipVO.OrderRecordPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<GtnesVipOrderDO>()
                .eq(GtnesVipOrderDO::getDeviceFingerprint, reqVO.getDeviceFingerprint())
                .orderByDesc(GtnesVipOrderDO::getId));
    }

    /** 管理后台统计某设备的已支付订单数与已支付总金额（分） */
    default GtnesVipVO.OrderRecordStatisticsRespVO selectOrderRecordStatistics(String deviceFingerprint) {
        java.util.List<GtnesVipOrderDO> paidList = selectList(new LambdaQueryWrapperX<GtnesVipOrderDO>()
                .eq(GtnesVipOrderDO::getDeviceFingerprint, deviceFingerprint)
                .eq(GtnesVipOrderDO::getStatus, 10));
        GtnesVipVO.OrderRecordStatisticsRespVO respVO = new GtnesVipVO.OrderRecordStatisticsRespVO();
        respVO.setPaidOrderCount(paidList.size());
        respVO.setPaidTotalAmount(paidList.stream()
                .mapToInt(record -> record.getPrice() == null ? 0 : record.getPrice()).sum());
        return respVO;
    }

    /** 桌面端：查询某设备某软件的已支付/已退款订单（最近在前，最多 10 条） */
    default java.util.List<GtnesVipOrderDO> selectPaidOrderList(String deviceFingerprint, String appName) {
        return selectList(new LambdaQueryWrapperX<GtnesVipOrderDO>()
                .eq(GtnesVipOrderDO::getDeviceFingerprint, deviceFingerprint)
                .eq(GtnesVipOrderDO::getAppName, appName)
                .in(GtnesVipOrderDO::getStatus, 10, 20)
                .orderByDesc(GtnesVipOrderDO::getId)
                .last("LIMIT 10"));
    }

}
