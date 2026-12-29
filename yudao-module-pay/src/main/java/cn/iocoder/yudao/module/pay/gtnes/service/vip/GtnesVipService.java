package cn.iocoder.yudao.module.pay.gtnes.service.vip;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.pay.api.notify.dto.PayOrderNotifyReqDTO;
import cn.iocoder.yudao.module.pay.api.notify.dto.PayRefundNotifyReqDTO;
import cn.iocoder.yudao.module.pay.gtnes.controller.admin.vip.vo.GtnesVipVO;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip.GtnesVipPackageDO;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import java.util.List;

/**
 * PC 软件会员通用功能 Service
 *
 * 以 deviceFingerprint 识别 PC 桌面软件设备的会员身份；
 * 管理后台入口：基础设施 -> PC软件管理 -> 会员套餐 / 会员管理。
 */
public interface GtnesVipService {

    /** 查询指定分类下启用的套餐列表 */
    List<GtnesVipPackageDO> getEnabledPackages(String category);

    /** 查询管理后台的全部 PC 软件会员套餐 */
    List<GtnesVipPackageDO> getAllPackages();

    /** 新增 / 更新 PC 软件会员套餐（管理后台） */
    Long savePackage(@Valid GtnesVipVO.PackageSaveReq reqVO);

    /** 删除 PC 软件会员套餐（管理后台） */
    void deletePackage(Long id);

    /** 查询会员状态 */
    GtnesVipVO.StatusResp getStatus(@Valid GtnesVipVO.StatusReq reqVO);

    /** 同步本地累计已用次数（离线扣次后联网上报） */
    GtnesVipVO.StatusResp syncQuota(@Valid GtnesVipVO.QuotaSyncReq reqVO);

    /** 管理后台查询 PC 软件会员列表 */
    List<GtnesVipVO.MemberRespVO> getAdminMembers(@Valid GtnesVipVO.MemberPageReqVO reqVO);

    /**
     * 管理后台会员管理：修改总次数/已用次数/备注
     * 原 adjustMemberQuota（补次/重置）已合并至此，实现类中保留注释可恢复
     */
    void manageMember(@Valid GtnesVipVO.MemberManageReq reqVO);

    /** 管理后台分页查询某设备的 PC 软件会员订单记录 */
    PageResult<GtnesVipVO.OrderRecordRespVO> getAdminOrderRecords(@Valid GtnesVipVO.OrderRecordPageReqVO reqVO);

    /** 管理后台统计某设备的已支付订单数与已支付总金额 */
    GtnesVipVO.OrderRecordStatisticsRespVO getAdminOrderRecordStatistics(@NotBlank(message = "设备指纹不能为空") String deviceFingerprint);

    /** 管理后台发起 PC 软件会员订单全额退款（权益不自动回收，需人工调整到期时间） */
    void refundAdminOrder(@Valid GtnesVipVO.OrderRefundReq reqVO, String userIp);

    /** 退款结果回调：校验并将订单置为已退款（幂等） */
    Boolean handleRefundNotify(@Valid PayRefundNotifyReqDTO reqDTO);

    /** 创建会员订单并返回扫码支付内容 */
    GtnesVipVO.OrderCreateResp createOrder(@Valid GtnesVipVO.OrderCreateReq reqVO, String userIp);

    /** 桌面端：查询会员支付应用当前启用的支付渠道编码列表（客户端据此展示支付方式） */
    List<String> getEnabledPayChannelCodes();

    /** 主动同步并查询订单支付状态 */
    GtnesVipVO.OrderStatusResp getOrderStatus(String merchantOrderId, Long payOrderId);

    /** 桌面端：查询某设备某软件的已支付订单列表（个人中心展示，最多 10 条） */
    java.util.List<GtnesVipVO.ClientOrderResp> getClientPaidOrders(@NotBlank(message = "设备指纹不能为空") String deviceFingerprint,
                                                                   String appName);

    /** 支付成功回调：校验并开通会员（幂等） */
    Boolean handlePayNotify(@Valid PayOrderNotifyReqDTO reqDTO);

}
