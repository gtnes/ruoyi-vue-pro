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

    // 【已停用 2026-12-28】已支付统计依赖 pay_order 状态，改由 GtnesVipServiceImpl.getAdminOrderRecordStatistics
    // 批量关联 pay_order 实现（本表不再冗余 status 字段）
    // 恢复方式：还原下方方法，并在 GtnesVipServiceImpl 中还原调用
    // /** 管理后台统计某设备的已支付订单数与已支付总金额（分） */
    // default GtnesVipVO.OrderRecordStatisticsRespVO selectOrderRecordStatistics(String deviceFingerprint) {
    //     java.util.List<GtnesVipOrderDO> paidList = selectList(new LambdaQueryWrapperX<GtnesVipOrderDO>()
    //             .eq(GtnesVipOrderDO::getDeviceFingerprint, deviceFingerprint)
    //             .eq(GtnesVipOrderDO::getStatus, 10));
    //     GtnesVipVO.OrderRecordStatisticsRespVO respVO = new GtnesVipVO.OrderRecordStatisticsRespVO();
    //     respVO.setPaidOrderCount(paidList.size());
    //     respVO.setPaidTotalAmount(paidList.stream()
    //             .mapToInt(record -> record.getPrice() == null ? 0 : record.getPrice()).sum());
    //     return respVO;
    // }

    /**
     * 桌面端：查询某设备某软件的最近订单（最近在前，取 50 条备选）。
     * 【2026-12-28 改造】本表不再冗余 status，"已支付/已退款" 过滤改由 Service 批量关联
     * pay_order.status 后完成，再截取前 10 条
     */
    default java.util.List<GtnesVipOrderDO> selectRecentOrderList(String deviceFingerprint, String appName) {
        return selectList(new LambdaQueryWrapperX<GtnesVipOrderDO>()
                .eq(GtnesVipOrderDO::getDeviceFingerprint, deviceFingerprint)
                .eq(GtnesVipOrderDO::getAppName, appName)
                .orderByDesc(GtnesVipOrderDO::getId)
                .last("LIMIT 50"));
    }

}
