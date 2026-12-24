package cn.iocoder.yudao.module.pay.gtnes.service.vip;

import cn.iocoder.yudao.module.pay.api.notify.dto.PayOrderNotifyReqDTO;
import cn.iocoder.yudao.module.pay.gtnes.controller.admin.vip.vo.GtnesVipVO;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip.GtnesVipPackageDO;

import javax.validation.Valid;
import java.util.List;

/**
 * 会员通用功能 Service
 */
public interface GtnesVipService {

    /** 查询指定分类下启用的套餐列表 */
    List<GtnesVipPackageDO> getEnabledPackages(String category);

    /** 查询管理后台的全部套餐 */
    List<GtnesVipPackageDO> getAllPackages();

    /** 新增 / 更新套餐（管理后台） */
    Long savePackage(@Valid GtnesVipVO.PackageSaveReq reqVO);

    /** 删除套餐（管理后台） */
    void deletePackage(Long id);

    /** 查询会员状态 */
    GtnesVipVO.StatusResp getStatus(@Valid GtnesVipVO.StatusReq reqVO);

    /** 创建会员订单并返回扫码支付内容 */
    GtnesVipVO.OrderCreateResp createOrder(@Valid GtnesVipVO.OrderCreateReq reqVO, String userIp);

    /** 主动同步并查询订单支付状态 */
    GtnesVipVO.OrderStatusResp getOrderStatus(String merchantOrderId, Long payOrderId);

    /** 支付成功回调：校验并开通会员（幂等） */
    Boolean handlePayNotify(@Valid PayOrderNotifyReqDTO reqDTO);

}
