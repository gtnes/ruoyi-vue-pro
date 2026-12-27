package cn.iocoder.yudao.module.pay.gtnes.service.vip;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.pay.api.notify.dto.PayOrderNotifyReqDTO;
import cn.iocoder.yudao.module.pay.api.order.PayOrderApi;
import cn.iocoder.yudao.module.pay.api.order.dto.PayOrderCreateReqDTO;
import cn.iocoder.yudao.module.pay.api.notify.dto.PayRefundNotifyReqDTO;
import cn.iocoder.yudao.module.pay.api.refund.PayRefundApi;
import cn.iocoder.yudao.module.pay.api.refund.dto.PayRefundCreateReqDTO;
import cn.iocoder.yudao.module.pay.api.refund.dto.PayRefundRespDTO;
import cn.iocoder.yudao.module.pay.enums.refund.PayRefundStatusEnum;
import cn.iocoder.yudao.module.pay.controller.admin.order.vo.PayOrderSubmitReqVO;
import cn.iocoder.yudao.module.pay.controller.admin.order.vo.PayOrderSubmitRespVO;
import cn.iocoder.yudao.module.pay.dal.dataobject.order.PayOrderDO;
import cn.iocoder.yudao.module.pay.enums.order.PayOrderStatusEnum;
import cn.iocoder.yudao.module.pay.framework.pay.config.PayProperties;
import cn.iocoder.yudao.module.pay.gtnes.controller.admin.vip.vo.GtnesVipVO;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.softwarerecord.GtnesSoftwareRecordDO;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip.GtnesVipMemberDO;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip.GtnesVipOrderDO;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip.GtnesVipPackageDO;
import cn.iocoder.yudao.module.pay.gtnes.dal.mysql.softwarerecord.GtnesSoftwareRecordMapper;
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
import static cn.iocoder.yudao.framework.common.util.json.JsonUtils.toJsonString;

/**
 * PC 软件会员通用功能 Service 实现
 *
 * 桌面端以 deviceFingerprint 识别会员身份，无需登录态；
 * 下单复用 pay 模块的 PayOrderApi.createOrder + PayOrderService.submitOrder，
 * 支付结果通过 pay_app.order_notify_url 回调到 handlePayNotify 开通会员。
 * 管理后台入口：基础设施 -> PC软件管理 -> 会员套餐 / 会员管理。
 */
@Service
@Slf4j
public class GtnesVipServiceImpl implements GtnesVipService {

    /** 默认支付渠道：微信 Native（扫码支付） */
    private static final String DEFAULT_PAY_CHANNEL = "wx_native";

    /** 套餐默认分类（对应客户端 APP_NAME） */
    private static final String DEFAULT_CATEGORY = "Documentlayout";

    /** 商品标题前缀 / 商品描述默认值（前端未传时使用） */
    private static final String DEFAULT_SUBJECT_PREFIX = "会员";
    private static final String DEFAULT_BODY = "会员套餐购买";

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
    private GtnesSoftwareRecordMapper gtnesSoftwareRecordMapper;
    @Resource
    private PayOrderApi payOrderApi;
    @Resource
    private PayRefundApi payRefundApi;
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
        GtnesVipMemberDO member = memberMapper.selectByFingerprintAndApp(
                reqVO.getDeviceFingerprint(), reqVO.getAppName());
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
        resp.setQuotaVersion(member.getQuotaVersion() == null ? 0 : member.getQuotaVersion());
        return resp;
    }

    @Override
    public GtnesVipVO.StatusResp syncQuota(GtnesVipVO.QuotaSyncReq reqVO) {
        GtnesVipMemberDO member = memberMapper.selectByFingerprintAndApp(
                reqVO.getDeviceFingerprint(), reqVO.getAppName());
        if (member == null) {
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_NOT_FOUND);
        }
        // 客户端版本号落后于云端（后台刚做过补次/重置）：忽略本次上报，让客户端以云端为准
        int cloudVersion = member.getQuotaVersion() == null ? 0 : member.getQuotaVersion();
        int clientVersion = reqVO.getQuotaVersion() == null ? 0 : reqVO.getQuotaVersion();
        if (clientVersion >= cloudVersion) {
            // 幂等上报：只增不减，避免离线多次上报或乱序上报导致统计偏差
            memberMapper.syncUsedQuota(reqVO.getDeviceFingerprint(), reqVO.getAppName(), reqVO.getUsedQuota());
        }
        return getStatus(new GtnesVipVO.StatusReq()
                .setDeviceFingerprint(reqVO.getDeviceFingerprint())
                .setAppName(reqVO.getAppName()));
    }

    @Override
    public List<GtnesVipVO.MemberRespVO> getAdminMembers(GtnesVipVO.MemberPageReqVO reqVO) {
        List<GtnesVipMemberDO> members = memberMapper.selectMemberList(
                reqVO.getDeviceFingerprint(), reqVO.getPackageName(), reqVO.getAppName());
        // 批量查询软件使用记录，补充 IP 与软件平台（表按设备指纹唯一存储）
        java.util.Set<String> fingerprints = new java.util.HashSet<>();
        for (GtnesVipMemberDO member : members) {
            if (StrUtil.isNotBlank(member.getDeviceFingerprint())) {
                fingerprints.add(member.getDeviceFingerprint());
            }
        }
        java.util.Map<String, GtnesSoftwareRecordDO> recordMap = fingerprints.isEmpty()
                ? java.util.Collections.emptyMap()
                : gtnesSoftwareRecordMapper.selectByFingerprints(fingerprints).stream()
                        .collect(java.util.stream.Collectors.toMap(
                                GtnesSoftwareRecordDO::getDeviceFingerprint, r -> r, (a, b) -> a));
        LocalDateTime now = LocalDateTime.now();
        List<GtnesVipVO.MemberRespVO> result = new java.util.ArrayList<>(members.size());
        for (GtnesVipMemberDO member : members) {
            GtnesVipVO.MemberRespVO vo = BeanUtils.toBean(member, GtnesVipVO.MemberRespVO.class);
            GtnesSoftwareRecordDO record = recordMap.get(member.getDeviceFingerprint());
            if (record != null) {
                vo.setIp(record.getIp());
                vo.setPlatform(record.getPlatform());
            }
            Integer total = member.getTotalQuota();
            Integer used = member.getUsedQuota() == null ? 0 : member.getUsedQuota();
            vo.setUsedQuota(used);
            vo.setRemainingQuota(total == null || total < 0 ? -1 : Math.max(0, total - used));
            boolean timeValid = member.getExpireTime() != null && member.getExpireTime().isAfter(now);
            boolean quotaValid = total == null || total < 0 || used < total;
            vo.setIsMember(timeValid && quotaValid);
            result.add(vo);
        }
        return result;
    }

    /**
     * 【已停用 2026-12-25】补次/重置二合一入口，已被 {@link #manageMember(MemberManageReq)} 替代
     * （原"补次"= 管理弹窗中直接修改总次数；"重置"= 已用次数改回 0）。
     * 恢复方式：还原下方方法体，并将 Controller 的 /admin/member/manage 端点换回 /admin/member/quota-adjust
     */
    // @Override
    // public void adjustMemberQuota(GtnesVipVO.MemberQuotaAdjustReq reqVO) {
    //     GtnesVipMemberDO member = memberMapper.selectById(reqVO.getId());
    //     if (member == null) {
    //         throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_NOT_FOUND);
    //     }
    //     if ("add".equals(reqVO.getMode())) {
    //         if (reqVO.getAddCount() == null || reqVO.getAddCount() < 1) {
    //             throw exception(GtnesVipErrorCodeConstants.VIP_QUOTA_ADJUST_PARAM_INVALID);
    //         }
    //         // 不限次数(-1)的会员无需补次；有限次数则 total_quota +N 且版本号 +1
    //         if (member.getTotalQuota() == null || member.getTotalQuota() >= 0) {
    //             memberMapper.addTotalQuota(reqVO.getId(), reqVO.getAddCount());
    //         }
    //     } else if ("reset".equals(reqVO.getMode())) {
    //         memberMapper.resetUsedQuota(reqVO.getId());
    //     } else {
    //         throw exception(GtnesVipErrorCodeConstants.VIP_QUOTA_ADJUST_PARAM_INVALID);
    //     }
    // }

    @Override
    public void manageMember(GtnesVipVO.MemberManageReq reqVO) {
        GtnesVipMemberDO member = memberMapper.selectById(reqVO.getId());
        if (member == null) {
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_NOT_FOUND);
        }
        // 仅更新传入的字段；总次数/已用次数发生变化时递增版本号，客户端下次同步以云端为准覆盖本地计数
        GtnesVipMemberDO update = new GtnesVipMemberDO();
        update.setId(member.getId());
        boolean quotaChanged = false;
        if (reqVO.getTotalQuota() != null) {
            update.setTotalQuota(reqVO.getTotalQuota());
            quotaChanged = !Objects.equals(member.getTotalQuota(), reqVO.getTotalQuota());
        }
        if (reqVO.getUsedQuota() != null) {
            update.setUsedQuota(reqVO.getUsedQuota());
            quotaChanged = quotaChanged || !Objects.equals(member.getUsedQuota(), reqVO.getUsedQuota());
        }
        if (reqVO.getRemark() != null) {
            update.setRemark(reqVO.getRemark());
        }
        if (quotaChanged) {
            update.setQuotaVersion((member.getQuotaVersion() == null ? 0 : member.getQuotaVersion()) + 1);
        }
        memberMapper.updateById(update);
        log.info("[manageMember][会员({}) 设备({}) 软件({}) 总次数({}->{}) 已用次数({}->{}) 备注({})]",
                member.getId(), member.getDeviceFingerprint(), member.getAppName(),
                member.getTotalQuota(), update.getTotalQuota(),
                member.getUsedQuota(), update.getUsedQuota(), update.getRemark());
    }

    @Override
    public PageResult<GtnesVipVO.OrderRecordRespVO> getAdminOrderRecords(GtnesVipVO.OrderRecordPageReqVO reqVO) {
        PageResult<GtnesVipOrderDO> pageResult = orderMapper.selectOrderRecordPage(reqVO);
        return BeanUtils.toBean(pageResult, GtnesVipVO.OrderRecordRespVO.class);
    }

    @Override
    public GtnesVipVO.OrderRecordStatisticsRespVO getAdminOrderRecordStatistics(String deviceFingerprint) {
        return orderMapper.selectOrderRecordStatistics(deviceFingerprint);
    }

    @Override
    public java.util.List<GtnesVipVO.ClientOrderResp> getClientPaidOrders(String deviceFingerprint, String appName) {
        java.util.List<GtnesVipOrderDO> list = orderMapper.selectPaidOrderList(deviceFingerprint, appName);
        return BeanUtils.toBean(list, GtnesVipVO.ClientOrderResp.class);
    }

    /** 退款原因默认值 */
    private static final String DEFAULT_REFUND_REASON = "管理后台会员订单退款";

    @Override
    public void refundAdminOrder(GtnesVipVO.OrderRefundReq reqVO, String userIp) {
        // 1. 校验订单可退款：存在、已支付、未发起过退款
        GtnesVipOrderDO order = orderMapper.selectById(reqVO.getId());
        if (order == null) {
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_NOT_FOUND);
        }
        if (!PayOrderStatusEnum.isSuccess(order.getStatus())) {
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_REFUND_FAIL_NOT_SUCCESS);
        }
        if (order.getRefundOrderId() != null) {
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_REFUND_FAIL_REFUNDED);
        }
        // 2. 创建全额退款单（会员订单无登录用户，不携带 userId/userType）
        String reason = StrUtil.blankToDefault(reqVO.getReason(), DEFAULT_REFUND_REASON);
        Long payRefundId = payRefundApi.createRefund(new PayRefundCreateReqDTO()
                .setAppKey(payProperties.getVipPayAppKey())
                .setUserIp(userIp)
                .setMerchantOrderId(order.getMerchantOrderId())
                .setMerchantRefundId(order.getId() + "-refund")
                .setReason(reason)
                .setPrice(order.getPrice()));
        // 3. 记录退款单到会员订单（退款成功后由 /pay/vip/refund-notify 回调更新状态）
        orderMapper.updateById(new GtnesVipOrderDO().setId(order.getId())
                .setRefundOrderId(payRefundId)
                .setRefundPrice(order.getPrice()));
        log.info("[refundAdminOrder][会员订单({}) 发起退款，退款单({})，金额({}分)]",
                order.getId(), payRefundId, order.getPrice());
    }

    @Override
    public Boolean handleRefundNotify(PayRefundNotifyReqDTO reqDTO) {
        // 1. 校验会员订单存在，且退款单归属本订单
        // 注意：匹配键用 merchantRefundId（会员订单 id + "-refund"，确定性生成），不用 refundOrderId——
        // 渠道提交退款失败时（如商户余额不足）refundAdminOrder 会抛异常导致 refundOrderId 未写回，
        // 后续重试发起、以及渠道结果通知都无法用 refundOrderId 匹配，曾导致"退款单编号不匹配"死循环
        GtnesVipOrderDO order = orderMapper.selectByMerchantOrderId(reqDTO.getMerchantOrderId());
        if (order == null) {
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_NOT_FOUND);
        }
        if (!Objects.equals(reqDTO.getMerchantRefundId(), order.getId() + "-refund")) {
            log.error("[handleRefundNotify][order({}) 退款单不匹配({})，请进行处理！订单数据是：{}]",
                    order.getId(), reqDTO.getPayRefundId(), toJsonString(order));
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_REFUND_FAIL_REFUND_ORDER_ID_ERROR);
        }
        // 2. 查询退款单：仅退款成功时写回订单；失败/结果未知的通知直接确认返回，避免通知任务反复重试
        PayRefundRespDTO refund = payRefundApi.getRefund(reqDTO.getPayRefundId());
        if (refund == null) {
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_REFUND_FAIL_REFUND_NOT_FOUND);
        }
        if (!PayRefundStatusEnum.isSuccess(refund.getStatus())) {
            log.info("[handleRefundNotify][order({}) 退款单({}) 状态({}) 非退款成功，无需写回，直接确认]",
                    order.getId(), reqDTO.getPayRefundId(), refund.getStatus());
            return true;
        }
        // 3. 幂等更新订单状态为已退款（仅当仍为已支付时更新），并补全退款单编号/金额（覆盖"发起时渠道失败未写回"的场景）
        int updated = orderMapper.update(new GtnesVipOrderDO()
                        .setStatus(PayOrderStatusEnum.REFUND.getStatus())
                        .setRefundOrderId(reqDTO.getPayRefundId())
                        .setRefundPrice(order.getPrice())
                        .setRefundTime(refund.getSuccessTime()),
                new LambdaQueryWrapperX<GtnesVipOrderDO>()
                        .eq(GtnesVipOrderDO::getId, order.getId())
                        .eq(GtnesVipOrderDO::getStatus, PayOrderStatusEnum.SUCCESS.getStatus()));
        if (updated == 0) {
            log.info("[handleRefundNotify][会员订单({}) 已处理过退款回调，幂等返回]", order.getId());
        }
        return true;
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
        String subjectPrefix = StrUtil.blankToDefault(reqVO.getSubjectPrefix(), DEFAULT_SUBJECT_PREFIX);
        String body = StrUtil.blankToDefault(reqVO.getBody(), DEFAULT_BODY);
        Long payOrderId;
        PayOrderSubmitRespVO submitResp;
        try {
            payOrderId = payOrderApi.createOrder(new PayOrderCreateReqDTO()
                    .setAppKey(payProperties.getVipPayAppKey())
                    .setUserIp(userIp)
                    .setUserType(UserTypeEnum.MEMBER.getValue())
                    .setMerchantOrderId(merchantOrderId)
                    .setSubject(subjectPrefix + "-" + pkg.getName())
                    .setBody(body)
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
                .setDeviceFingerprint(vipOrder.getDeviceFingerprint())
                .setAppName(vipOrder.getAppName()));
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
        // 会员身份 = 设备指纹 + 软件名称：同一设备不同软件各自开通，互不影响；仅同软件再次购买时续期
        GtnesVipMemberDO member = memberMapper.selectByFingerprintAndApp(
                vipOrder.getDeviceFingerprint(), vipOrder.getAppName());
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
            // 该设备 + 该软件首笔订单：新建独立会员记录
            memberMapper.insert(memberDO);
        } else {
            // 同设备同软件再次购买：在剩余有效期基础上续期
            memberDO.setId(member.getId());
            memberMapper.updateById(memberDO);
        }
        log.info("[activateMembership][设备({}) 软件({}) 开通套餐({}) 到期时间({})]",
                vipOrder.getDeviceFingerprint(), vipOrder.getAppName(), vipOrder.getPackageName(), memberDO.getExpireTime());
    }

}
