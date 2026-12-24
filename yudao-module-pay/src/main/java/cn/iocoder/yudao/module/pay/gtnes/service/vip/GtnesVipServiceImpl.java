package cn.iocoder.yudao.module.pay.gtnes.service.vip;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.pay.api.notify.dto.PayOrderNotifyReqDTO;
import cn.iocoder.yudao.module.pay.api.order.PayOrderApi;
import cn.iocoder.yudao.module.pay.api.order.dto.PayOrderCreateReqDTO;
import cn.iocoder.yudao.module.pay.controller.admin.order.vo.PayOrderSubmitReqVO;
import cn.iocoder.yudao.module.pay.controller.admin.order.vo.PayOrderSubmitRespVO;
import cn.iocoder.yudao.module.pay.dal.dataobject.order.PayOrderDO;
import cn.iocoder.yudao.module.pay.enums.order.PayOrderStatusEnum;
import cn.iocoder.yudao.module.pay.framework.pay.config.PayProperties;
import cn.iocoder.yudao.module.pay.gtnes.controller.admin.vip.vo.GtnesVipVO;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip.GtnesVipMemberDO;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip.GtnesVipOrderDO;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip.GtnesVipPackageDO;
import cn.iocoder.yudao.module.pay.gtnes.dal.mysql.vip.GtnesVipMemberMapper;
import cn.iocoder.yudao.module.pay.gtnes.dal.mysql.vip.GtnesVipOrderMapper;
import cn.iocoder.yudao.module.pay.gtnes.dal.mysql.vip.GtnesVipPackageMapper;
import cn.iocoder.yudao.module.pay.gtnes.enums.GtnesVipErrorCodeConstants;
import cn.iocoder.yudao.module.pay.service.order.PayOrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

/**
 * 会员通用功能 Service 实现
 *
 * 桌面端以 deviceFingerprint 识别会员身份，无需登录态；
 * 下单复用 pay 模块的 PayOrderApi.createOrder + PayOrderService.submitOrder，
 * 支付结果通过 pay_app.order_notify_url 回调到 handlePayNotify 开通会员。
 */
@Service
@Slf4j
public class GtnesVipServiceImpl implements GtnesVipService {

    /** 默认支付渠道：微信 Native（扫码支付） */
    private static final String DEFAULT_PAY_CHANNEL = "wx_native";

    /** 套餐默认分类（对应客户端 APP_NAME） */
    private static final String DEFAULT_CATEGORY = "Documentlayout";

    /** 支付单 / 会员订单默认有效期（分钟） */
    private static final long ORDER_EXPIRE_MINUTES = 30L;

    /** 长期有效时折算的天数（100 年） */
    private static final int LONG_TERM_VALID_DAYS = 36500;

    @Resource
    private GtnesVipPackageMapper packageMapper;
    @Resource
    private GtnesVipOrderMapper orderMapper;
    @Resource
    private GtnesVipMemberMapper memberMapper;
    @Resource
    private PayOrderApi payOrderApi;
    @Resource
    private PayOrderService payOrderService;
    @Resource
    private PayProperties payProperties;

    @Override
    public List<GtnesVipPackageDO> getEnabledPackages(String category) {
        return packageMapper.selectListEnabled(category);
    }

    @Override
    public List<GtnesVipPackageDO> getAllPackages() {
        return packageMapper.selectList(new LambdaQueryWrapperX<GtnesVipPackageDO>()
                .orderByAsc(GtnesVipPackageDO::getSort)
                .orderByAsc(GtnesVipPackageDO::getId));
    }

    @Override
    public Long savePackage(GtnesVipVO.PackageSaveReq reqVO) {
        GtnesVipPackageDO bean = BeanUtils.toBean(reqVO, GtnesVipPackageDO.class);
        bean.setCategory(StrUtil.blankToDefault(StrUtil.trim(bean.getCategory()), DEFAULT_CATEGORY));
        if (bean.getId() == null) {
            if (bean.getStatus() == null) {
                bean.setStatus(0);
            }
            if (bean.getSort() == null) {
                bean.setSort(0);
            }
            if (bean.getRecommended() == null) {
                bean.setRecommended(false);
            }
            packageMapper.insert(bean);
            return bean.getId();
        }
        packageMapper.updateById(bean);
        return bean.getId();
    }

    @Override
    public void deletePackage(Long id) {
        packageMapper.deleteById(id);
    }

    @Override
    public GtnesVipVO.StatusResp getStatus(GtnesVipVO.StatusReq reqVO) {
        GtnesVipVO.StatusResp resp = new GtnesVipVO.StatusResp();
        resp.setIsMember(false);
        resp.setRemainingQuota(0);
        GtnesVipMemberDO member = memberMapper.selectByDeviceFingerprint(reqVO.getDeviceFingerprint());
        if (member == null) {
            return resp;
        }
        LocalDateTime now = LocalDateTime.now();
        Integer totalQuota = member.getTotalQuota();
        boolean timeValid = member.getExpireTime() != null && member.getExpireTime().isAfter(now);
        boolean quotaValid = totalQuota == null || totalQuota < 0
                || (member.getUsedQuota() != null && member.getUsedQuota() < totalQuota);
        resp.setIsMember(timeValid && quotaValid);
        resp.setExpireTime(member.getExpireTime());
        resp.setPackageName(member.getPackageName());
        resp.setTotalQuota(totalQuota);
        resp.setUsedQuota(member.getUsedQuota() == null ? 0 : member.getUsedQuota());
        resp.setRemainingQuota(totalQuota == null || totalQuota < 0 ? -1
                : Math.max(0, totalQuota - resp.getUsedQuota()));
        return resp;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GtnesVipVO.OrderCreateResp createOrder(GtnesVipVO.OrderCreateReq reqVO, String userIp) {
        // 1. 校验套餐：必须存在、启用且属于当前客户端分类
        GtnesVipPackageDO pkg = packageMapper.selectById(reqVO.getPackageId());
        if (pkg == null || !Objects.equals(pkg.getStatus(), 0)
                || !Objects.equals(pkg.getCategory(), reqVO.getCategory())) {
            throw exception(GtnesVipErrorCodeConstants.VIP_PACKAGE_NOT_FOUND);
        }
        String payChannel = StrUtil.blankToDefault(reqVO.getPayChannel(), DEFAULT_PAY_CHANNEL);
        LocalDateTime expireTime = LocalDateTime.now().plusMinutes(ORDER_EXPIRE_MINUTES);
        String merchantOrderId = "VIP" + DateUtil.format(DateUtil.date(), "yyyyMMddHHmmssSSS")
                + RandomUtil.randomNumbers(6);

        // 2. 创建会员订单
        GtnesVipOrderDO vipOrder = GtnesVipOrderDO.builder()
                .merchantOrderId(merchantOrderId)
                .deviceFingerprint(reqVO.getDeviceFingerprint())
                .appName(reqVO.getAppName())
                .appType(reqVO.getAppType())
                .packageId(pkg.getId())
                .packageName(pkg.getName())
                .price(pkg.getPrice())
                .quota(pkg.getQuota())
                .validDays(pkg.getValidDays())
                .payChannel(payChannel)
                .status(PayOrderStatusEnum.WAITING.getStatus())
                .expireTime(expireTime)
                .build();
        orderMapper.insert(vipOrder);

        // 3. 创建并提交支付单，获取扫码内容（wx_native 返回 codeUrl）
        Long payOrderId;
        PayOrderSubmitRespVO submitResp;
        try {
            payOrderId = payOrderApi.createOrder(new PayOrderCreateReqDTO()
                    .setAppKey(payProperties.getVipPayAppKey())
                    .setUserIp(userIp)
                    .setUserType(UserTypeEnum.MEMBER.getValue())
                    .setMerchantOrderId(merchantOrderId)
                    .setSubject("会员-" + pkg.getName())
                    .setBody("会员套餐购买")
                    .setPrice(pkg.getPrice())
                    .setExpireTime(expireTime));
            submitResp = payOrderService.submitOrder(new PayOrderSubmitReqVO()
                    .setId(payOrderId)
                    .setChannelCode(payChannel), userIp);
            if (submitResp == null || StrUtil.isEmpty(submitResp.getDisplayContent())) {
                throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_CREATE_FAIL);
            }
        } catch (Exception ex) {
            // 下单失败时关闭会员订单，避免残留待支付订单
            orderMapper.updateById(new GtnesVipOrderDO()
                    .setId(vipOrder.getId())
                    .setStatus(PayOrderStatusEnum.CLOSED.getStatus()));
            log.error("[createOrder][会员订单({}) 创建支付单失败]", merchantOrderId, ex);
            throw ex instanceof cn.iocoder.yudao.framework.common.exception.ServiceException
                    ? (cn.iocoder.yudao.framework.common.exception.ServiceException) ex
                    : exception(GtnesVipErrorCodeConstants.VIP_ORDER_CREATE_FAIL);
        }
        orderMapper.updateById(new GtnesVipOrderDO()
                .setId(vipOrder.getId())
                .setPayOrderId(payOrderId));

        // 4. 组装响应
        GtnesVipVO.OrderCreateResp resp = new GtnesVipVO.OrderCreateResp();
        resp.setMerchantOrderId(merchantOrderId);
        resp.setPayOrderId(payOrderId);
        resp.setPayChannel(payChannel);
        resp.setPrice(pkg.getPrice());
        resp.setDisplayMode(submitResp.getDisplayMode());
        resp.setCodeUrl(submitResp.getDisplayContent());
        resp.setExpireTime(expireTime);
        return resp;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GtnesVipVO.OrderStatusResp getOrderStatus(String merchantOrderId, Long payOrderId) {
        GtnesVipOrderDO vipOrder = orderMapper.selectByMerchantOrderId(merchantOrderId);
        if (vipOrder == null) {
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_NOT_FOUND);
        }
        if (payOrderId != null && !Objects.equals(payOrderId, vipOrder.getPayOrderId())) {
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_PAY_ORDER_ID_NOT_MATCH);
        }
        // 待支付且下单超过 10 秒时主动向支付渠道同步一次状态，避免回调延迟导致前端一直等待
        if (Objects.equals(vipOrder.getStatus(), PayOrderStatusEnum.WAITING.getStatus())
                && vipOrder.getPayOrderId() != null) {
            PayOrderDO payOrder = payOrderService.getOrder(vipOrder.getPayOrderId());
            if (payOrder != null && PayOrderStatusEnum.isWaiting(payOrder.getStatus())
                    && payOrder.getCreateTime() != null
                    && payOrder.getCreateTime().isBefore(LocalDateTime.now().minusSeconds(10))) {
                payOrderService.syncOrderQuietly(vipOrder.getPayOrderId());
                payOrder = payOrderService.getOrder(vipOrder.getPayOrderId());
            }
            if (payOrder != null) {
                if (PayOrderStatusEnum.isSuccess(payOrder.getStatus())) {
                    activateMembership(vipOrder, payOrder);
                } else if (PayOrderStatusEnum.isClosed(payOrder.getStatus())) {
                    orderMapper.updateById(new GtnesVipOrderDO()
                            .setId(vipOrder.getId())
                            .setStatus(PayOrderStatusEnum.CLOSED.getStatus()));
                }
            }
            vipOrder = orderMapper.selectById(vipOrder.getId());
        }
        GtnesVipVO.StatusResp memberStatus = getStatus(new GtnesVipVO.StatusReq()
                .setDeviceFingerprint(vipOrder.getDeviceFingerprint()));
        GtnesVipVO.OrderStatusResp resp = new GtnesVipVO.OrderStatusResp();
        resp.setMerchantOrderId(merchantOrderId);
        resp.setStatus(vipOrder.getStatus());
        resp.setPaid(PayOrderStatusEnum.isSuccess(vipOrder.getStatus()));
        resp.setIsMember(memberStatus.getIsMember());
        resp.setExpireTime(memberStatus.getExpireTime());
        return resp;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean handlePayNotify(PayOrderNotifyReqDTO reqDTO) {
        // 1. 校验会员订单与支付单一致性（防串单，参照 PayDemoOrderServiceImpl）
        GtnesVipOrderDO vipOrder = orderMapper.selectByMerchantOrderId(reqDTO.getMerchantOrderId());
        if (vipOrder == null) {
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_NOT_FOUND);
        }
        if (!Objects.equals(vipOrder.getPayOrderId(), reqDTO.getPayOrderId())) {
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_PAY_ORDER_ID_NOT_MATCH);
        }
        PayOrderDO payOrder = payOrderService.getOrder(reqDTO.getPayOrderId());
        if (payOrder == null || !PayOrderStatusEnum.isSuccess(payOrder.getStatus())) {
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_PAY_STATUS_NOT_SUCCESS);
        }
        if (!Objects.equals(payOrder.getPrice(), vipOrder.getPrice())) {
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_PAY_PRICE_NOT_MATCH);
        }
        // 2. 幂等开通会员
        activateMembership(vipOrder, payOrder);
        return true;
    }

    /**
     * 幂等开通会员：先原子更新订单状态，再写入 / 续期会员权益
     */
    private void activateMembership(GtnesVipOrderDO vipOrder, PayOrderDO payOrder) {
        int updated = orderMapper.update(new GtnesVipOrderDO()
                        .setStatus(PayOrderStatusEnum.SUCCESS.getStatus())
                        .setPayTime(LocalDateTime.now()),
                new LambdaQueryWrapperX<GtnesVipOrderDO>()
                        .eq(GtnesVipOrderDO::getId, vipOrder.getId())
                        .eq(GtnesVipOrderDO::getStatus, PayOrderStatusEnum.WAITING.getStatus()));
        if (updated == 0) {
            return; // 已处理过，幂等返回
        }
        LocalDateTime now = LocalDateTime.now();
        GtnesVipMemberDO member = memberMapper.selectByDeviceFingerprint(vipOrder.getDeviceFingerprint());
        LocalDateTime baseTime = member != null && member.getExpireTime() != null
                && member.getExpireTime().isAfter(now) ? member.getExpireTime() : now;
        int validDays = vipOrder.getValidDays() == null || vipOrder.getValidDays() < 0
                ? LONG_TERM_VALID_DAYS : vipOrder.getValidDays();
        GtnesVipMemberDO memberDO = GtnesVipMemberDO.builder()
                .deviceFingerprint(vipOrder.getDeviceFingerprint())
                .appName(vipOrder.getAppName())
                .appType(vipOrder.getAppType())
                .packageId(vipOrder.getPackageId())
                .packageName(vipOrder.getPackageName())
                .totalQuota(vipOrder.getQuota() == null ? -1 : vipOrder.getQuota())
                .usedQuota(0)
                .expireTime(baseTime.plusDays(validDays))
                .payOrderId(payOrder.getId())
                .build();
        if (member == null) {
            memberMapper.insert(memberDO);
        } else {
            memberDO.setId(member.getId());
            memberMapper.updateById(memberDO);
        }
        log.info("[activateMembership][设备({}) 开通套餐({}) 到期时间({})]",
                vipOrder.getDeviceFingerprint(), vipOrder.getPackageName(), memberDO.getExpireTime());
    }

}
