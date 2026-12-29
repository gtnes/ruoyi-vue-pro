package cn.iocoder.yudao.module.pay.gtnes.service.vip;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import cn.iocoder.yudao.module.pay.api.notify.dto.PayOrderNotifyReqDTO;
import cn.iocoder.yudao.module.pay.api.order.PayOrderApi;
import cn.iocoder.yudao.module.pay.api.order.dto.PayOrderCreateReqDTO;
import cn.iocoder.yudao.module.pay.dal.dataobject.app.PayAppDO;
import cn.iocoder.yudao.module.pay.dal.dataobject.channel.PayChannelDO;
import cn.iocoder.yudao.module.pay.service.app.PayAppService;
import cn.iocoder.yudao.module.pay.service.channel.PayChannelService;
import cn.iocoder.yudao.module.pay.api.notify.dto.PayRefundNotifyReqDTO;
import cn.iocoder.yudao.module.pay.api.refund.PayRefundApi;
import cn.iocoder.yudao.module.pay.api.refund.dto.PayRefundCreateReqDTO;
import cn.iocoder.yudao.module.pay.api.refund.dto.PayRefundRespDTO;
import cn.iocoder.yudao.module.pay.enums.refund.PayRefundStatusEnum;
import cn.iocoder.yudao.module.pay.controller.admin.order.vo.PayOrderSubmitReqVO;
import cn.iocoder.yudao.module.pay.controller.admin.order.vo.PayOrderSubmitRespVO;
import cn.iocoder.yudao.module.pay.dal.dataobject.order.PayOrderDO;
import cn.iocoder.yudao.module.pay.dal.dataobject.refund.PayRefundDO;
import cn.iocoder.yudao.module.pay.dal.mysql.order.PayOrderMapper;
import cn.iocoder.yudao.module.pay.dal.mysql.refund.PayRefundMapper;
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
    /** 支付单/退款单 Mapper：会员订单表不再冗余支付状态，展示与判断实时关联 pay_order / pay_refund */
    @Resource
    private PayOrderMapper payOrderMapper;
    @Resource
    private PayRefundMapper payRefundMapper;
    @Resource
    private PayOrderApi payOrderApi;
    @Resource
    private PayRefundApi payRefundApi;
    @Resource
    private PayOrderService payOrderService;
    @Resource
    private PayProperties payProperties;
    /** 支付应用/渠道服务：查询会员支付应用当前启用的渠道，供客户端按配置展示支付方式 */
    @Resource
    private PayAppService payAppService;
    @Resource
    private PayChannelService payChannelService;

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
        // 批量查询软件使用记录，补充 IP 与软件平台（表按 设备指纹+appType 唯一存储，同一设备每个软件各一条）
        java.util.Set<String> fingerprints = new java.util.HashSet<>();
        for (GtnesVipMemberDO member : members) {
            if (StrUtil.isNotBlank(member.getDeviceFingerprint())) {
                fingerprints.add(member.getDeviceFingerprint());
            }
        }
        java.util.List<GtnesSoftwareRecordDO> records = fingerprints.isEmpty()
                ? java.util.Collections.emptyList()
                : gtnesSoftwareRecordMapper.selectByFingerprints(fingerprints);
        // 组合键：设备指纹 + appType
        java.util.Map<String, GtnesSoftwareRecordDO> recordMap = records.stream()
                .filter(r -> r.getAppType() != null)
                .collect(java.util.stream.Collectors.toMap(
                        r -> r.getDeviceFingerprint() + ":" + r.getAppType(), r -> r, (a, b) -> a));
        // 兜底：appType 为空的旧记录，按设备指纹取第一条
        java.util.Map<String, GtnesSoftwareRecordDO> fingerprintFirstMap = records.stream()
                .collect(java.util.stream.Collectors.toMap(
                        GtnesSoftwareRecordDO::getDeviceFingerprint, r -> r, (a, b) -> a));
        LocalDateTime now = LocalDateTime.now();
        List<GtnesVipVO.MemberRespVO> result = new java.util.ArrayList<>(members.size());
        for (GtnesVipMemberDO member : members) {
            GtnesVipVO.MemberRespVO vo = BeanUtils.toBean(member, GtnesVipVO.MemberRespVO.class);
            GtnesSoftwareRecordDO record = (member.getAppType() == null)
                    ? fingerprintFirstMap.get(member.getDeviceFingerprint())
                    : recordMap.get(member.getDeviceFingerprint() + ":" + member.getAppType());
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
        // 仅更新传入的字段；总次数/已用次数/到期时间发生变化时递增版本号，客户端下次同步以云端为准覆盖本地计数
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
        // 到期时间：MyBatis-Plus updateById 不更新 null 字段，清空（长期有效）需通过 UpdateWrapper 显式 set null
        boolean expireCleared = Boolean.TRUE.equals(reqVO.getExpireTimeCleared());
        if (reqVO.getExpireTime() != null) {
            update.setExpireTime(reqVO.getExpireTime());
            quotaChanged = quotaChanged || !Objects.equals(member.getExpireTime(), reqVO.getExpireTime());
        } else if (expireCleared && member.getExpireTime() != null) {
            memberMapper.update(null, new LambdaUpdateWrapper<GtnesVipMemberDO>()
                    .eq(GtnesVipMemberDO::getId, member.getId())
                    .set(GtnesVipMemberDO::getExpireTime, null));
            quotaChanged = true;
        }
        if (reqVO.getRemark() != null) {
            update.setRemark(reqVO.getRemark());
        }
        if (quotaChanged) {
            update.setQuotaVersion((member.getQuotaVersion() == null ? 0 : member.getQuotaVersion()) + 1);
        }
        memberMapper.updateById(update);
        log.info("[manageMember][会员({}) 设备({}) 软件({}) 总次数({}->{}) 已用次数({}->{}) 到期时间({}->{}) 备注({})]",
                member.getId(), member.getDeviceFingerprint(), member.getAppName(),
                member.getTotalQuota(), update.getTotalQuota(),
                member.getUsedQuota(), update.getUsedQuota(),
                expireCleared ? "长期有效" : member.getExpireTime(),
                expireCleared ? "长期有效" : update.getExpireTime(), update.getRemark());
    }

    @Override
    public PageResult<GtnesVipVO.OrderRecordRespVO> getAdminOrderRecords(GtnesVipVO.OrderRecordPageReqVO reqVO) {
        PageResult<GtnesVipOrderDO> pageResult = orderMapper.selectOrderRecordPage(reqVO);
        List<GtnesVipVO.OrderRecordRespVO> vos = BeanUtils.toBean(pageResult.getList(), GtnesVipVO.OrderRecordRespVO.class);
        // 支付状态/支付时间/退款时间/退款金额实时关联 pay 模块取权威值（批量 IN 查询，避免 N+1）
        java.util.Map<Long, PayOrderDO> payOrderMap = getPayOrderMap(vos.stream()
                .map(GtnesVipVO.OrderRecordRespVO::getPayOrderId).collect(java.util.stream.Collectors.toSet()));
        java.util.Map<Long, PayRefundDO> refundMap = getRefundMap(vos.stream()
                .map(GtnesVipVO.OrderRecordRespVO::getRefundOrderId).collect(java.util.stream.Collectors.toSet()));
        for (GtnesVipVO.OrderRecordRespVO vo : vos) {
            fillPayInfo(vo::setStatus, vo::setPayTime, vo::setRefundTime, vo::setRefundPrice,
                    payOrderMap.get(vo.getPayOrderId()), refundMap.get(vo.getRefundOrderId()));
        }
        return new PageResult<>(vos, pageResult.getTotal());
    }

    @Override
    public GtnesVipVO.OrderRecordStatisticsRespVO getAdminOrderRecordStatistics(String deviceFingerprint) {
        // 已支付 = 关联 pay_order.status 为支付成功（已退款的支付单状态为已退款，天然不计入）
        List<GtnesVipOrderDO> orders = orderMapper.selectList(new LambdaQueryWrapperX<GtnesVipOrderDO>()
                .eq(GtnesVipOrderDO::getDeviceFingerprint, deviceFingerprint));
        java.util.Map<Long, PayOrderDO> payOrderMap = getPayOrderMap(orders.stream()
                .map(GtnesVipOrderDO::getPayOrderId).collect(java.util.stream.Collectors.toSet()));
        int paidCount = 0;
        int paidTotal = 0;
        for (GtnesVipOrderDO order : orders) {
            PayOrderDO payOrder = payOrderMap.get(order.getPayOrderId());
            if (payOrder != null && PayOrderStatusEnum.isSuccess(payOrder.getStatus())) {
                paidCount++;
                paidTotal += order.getPrice() == null ? 0 : order.getPrice();
            }
        }
        GtnesVipVO.OrderRecordStatisticsRespVO respVO = new GtnesVipVO.OrderRecordStatisticsRespVO();
        respVO.setPaidOrderCount(paidCount);
        respVO.setPaidTotalAmount(paidTotal);
        return respVO;
    }

    @Override
    public java.util.List<GtnesVipVO.ClientOrderResp> getClientPaidOrders(String deviceFingerprint, String appName) {
        // 取最近订单后按 pay_order.status 过滤"已支付/已退款"，再截取前 10 条
        List<GtnesVipOrderDO> list = orderMapper.selectRecentOrderList(deviceFingerprint, appName);
        java.util.Map<Long, PayOrderDO> payOrderMap = getPayOrderMap(list.stream()
                .map(GtnesVipOrderDO::getPayOrderId).collect(java.util.stream.Collectors.toSet()));
        List<GtnesVipVO.ClientOrderResp> result = new java.util.ArrayList<>();
        for (GtnesVipOrderDO order : list) {
            PayOrderDO payOrder = payOrderMap.get(order.getPayOrderId());
            if (payOrder == null || !PayOrderStatusEnum.isSuccess(payOrder.getStatus())
                    && !PayOrderStatusEnum.REFUND.getStatus().equals(payOrder.getStatus())) {
                continue;
            }
            GtnesVipVO.ClientOrderResp resp = BeanUtils.toBean(order, GtnesVipVO.ClientOrderResp.class);
            resp.setStatus(payOrder.getStatus());
            resp.setPayTime(payOrder.getSuccessTime());
            result.add(resp);
            if (result.size() >= 10) {
                break;
            }
        }
        return result;
    }

    /** 批量查询支付单（按 id 集合），用于会员订单展示/判断时实时取支付状态 */
    private java.util.Map<Long, PayOrderDO> getPayOrderMap(java.util.Set<Long> payOrderIds) {
        payOrderIds.removeIf(Objects::isNull);
        if (payOrderIds.isEmpty()) {
            return java.util.Collections.emptyMap();
        }
        return payOrderMapper.selectList(new LambdaQueryWrapperX<PayOrderDO>()
                        .in(PayOrderDO::getId, payOrderIds)).stream()
                .collect(java.util.stream.Collectors.toMap(PayOrderDO::getId, r -> r, (a, b) -> a));
    }

    /** 批量查询退款单（按 id 集合），用于取退款成功时间/退款金额 */
    private java.util.Map<Long, PayRefundDO> getRefundMap(java.util.Set<Long> refundOrderIds) {
        refundOrderIds.removeIf(Objects::isNull);
        if (refundOrderIds.isEmpty()) {
            return java.util.Collections.emptyMap();
        }
        return payRefundMapper.selectList(new LambdaQueryWrapperX<PayRefundDO>()
                        .in(PayRefundDO::getId, refundOrderIds)).stream()
                .collect(java.util.stream.Collectors.toMap(PayRefundDO::getId, r -> r, (a, b) -> a));
    }

    /** 按支付单/退款单权威数据填充展示字段（状态、支付时间、退款时间、退款金额） */
    private void fillPayInfo(java.util.function.Consumer<Integer> statusSetter,
                             java.util.function.Consumer<LocalDateTime> payTimeSetter,
                             java.util.function.Consumer<LocalDateTime> refundTimeSetter,
                             java.util.function.Consumer<Integer> refundPriceSetter,
                             PayOrderDO payOrder, PayRefundDO refund) {
        statusSetter.accept(payOrder == null ? PayOrderStatusEnum.WAITING.getStatus() : payOrder.getStatus());
        payTimeSetter.accept(payOrder == null ? null : payOrder.getSuccessTime());
        if (refund != null) {
            refundTimeSetter.accept(refund.getSuccessTime());
            refundPriceSetter.accept(refund.getRefundPrice());
        }
    }

    /** 退款原因默认值 */
    private static final String DEFAULT_REFUND_REASON = "管理后台会员订单退款";

    @Override
    public void refundAdminOrder(GtnesVipVO.OrderRefundReq reqVO, String userIp) {
        // 1. 校验订单可退款：存在、已支付（以 pay_order.status 为准）、未发起过退款
        GtnesVipOrderDO order = orderMapper.selectById(reqVO.getId());
        if (order == null) {
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_NOT_FOUND);
        }
        PayOrderDO payOrder = payOrderMapper.selectById(order.getPayOrderId());
        // 【2026-12-28 改造】原判断为本表冗余 status 字段（注释保留）：
        // if (!PayOrderStatusEnum.isSuccess(order.getStatus())) { ... }
        if (payOrder == null || !PayOrderStatusEnum.isSuccess(payOrder.getStatus())) {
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
        // 3. 记录退款单编号到会员订单（"已发起退款"标记，防止重复发起）；
        //    退款金额/退款时间不再冗余保存，展示时实时关联 pay_refund 取值
        orderMapper.updateById(new GtnesVipOrderDO().setId(order.getId())
                .setRefundOrderId(payRefundId));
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
        // 2. 查询退款单：仅退款成功时确认返回；失败/结果未知的通知直接确认返回，避免通知任务反复重试
        PayRefundRespDTO refund = payRefundApi.getRefund(reqDTO.getPayRefundId());
        if (refund == null) {
            throw exception(GtnesVipErrorCodeConstants.VIP_ORDER_REFUND_FAIL_REFUND_NOT_FOUND);
        }
        if (!PayRefundStatusEnum.isSuccess(refund.getStatus())) {
            log.info("[handleRefundNotify][order({}) 退款单({}) 状态({}) 非退款成功，无需写回，直接确认]",
                    order.getId(), reqDTO.getPayRefundId(), refund.getStatus());
            return true;
        }
        // 3. 【2026-12-28 改造】本表不再冗余 status/refundTime/refundPrice，无需写回；
        //    展示时通过 refundOrderId 实时关联 pay_refund 取退款时间/金额。
        //    仅兜底补全 refundOrderId（覆盖"发起时写回失败"的极端场景），幂等
        if (order.getRefundOrderId() == null) {
            orderMapper.updateById(new GtnesVipOrderDO().setId(order.getId())
                    .setRefundOrderId(reqDTO.getPayRefundId()));
            log.info("[handleRefundNotify][会员订单({}) 兜底补全退款单编号({})]", order.getId(), reqDTO.getPayRefundId());
        }
        // 原状态写回逻辑（注释保留）：更新 status 为已退款 + refundOrderId/refundPrice/refundTime，
        // 恢复方式：还原 GtnesVipOrderDO 的冗余字段后还原下方更新
        // int updated = orderMapper.update(new GtnesVipOrderDO()
        //                 .setStatus(PayOrderStatusEnum.REFUND.getStatus())
        //                 .setRefundOrderId(reqDTO.getPayRefundId())
        //                 .setRefundPrice(order.getPrice())
        //                 .setRefundTime(refund.getSuccessTime()),
        //         new LambdaQueryWrapperX<GtnesVipOrderDO>()
        //                 .eq(GtnesVipOrderDO::getId, order.getId())
        //                 .eq(GtnesVipOrderDO::getStatus, PayOrderStatusEnum.SUCCESS.getStatus()));
        // if (updated == 0) {
        //     log.info("[handleRefundNotify][会员订单({}) 已处理过退款回调，幂等返回]", order.getId());
        // }
        log.info("[handleRefundNotify][会员订单({}) 退款成功确认，退款单({})]", order.getId(), reqDTO.getPayRefundId());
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

        // 2. 创建会员订单（【2026-12-28 改造】不再冗余 status/payChannel，支付状态以 pay_order 为准）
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
            // 下单失败时删除刚插入的会员订单，避免残留（【2026-12-28 改造】原为置为已关闭状态，注释保留：
            // orderMapper.updateById(new GtnesVipOrderDO().setId(vipOrder.getId())
            //         .setStatus(PayOrderStatusEnum.CLOSED.getStatus()));
            // 恢复方式：还原 GtnesVipOrderDO.status 字段后还原此处）
            orderMapper.deleteById(vipOrder.getId());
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
    public List<String> getEnabledPayChannelCodes() {
        // 以会员支付应用（payProperties.vipPayAppKey，下单用的同一个应用）实际启用的渠道为准，
        // 客户端据此展示支付方式，未配置的渠道（如支付宝）不再展示
        PayAppDO app = payAppService.validatePayApp(payProperties.getVipPayAppKey());
        List<String> codes = new java.util.ArrayList<>();
        for (PayChannelDO channel : payChannelService.getEnableChannelList(app.getId())) {
            if (channel.getCode() != null && !codes.contains(channel.getCode())) {
                codes.add(channel.getCode());
            }
        }
        return codes;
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
        // 支付状态以 pay_order 为权威来源（【2026-12-28 改造】不再读写本表冗余 status，注释保留原逻辑）
        PayOrderDO payOrder = vipOrder.getPayOrderId() == null
                ? null : payOrderService.getOrder(vipOrder.getPayOrderId());
        // 支付单仍待支付且创建超过 10 秒时主动向支付渠道同步一次状态，避免回调延迟导致前端一直等待
        if (payOrder != null && PayOrderStatusEnum.isWaiting(payOrder.getStatus())
                && payOrder.getCreateTime() != null
                && payOrder.getCreateTime().isBefore(LocalDateTime.now().minusSeconds(10))) {
            payOrderService.syncOrderQuietly(vipOrder.getPayOrderId());
            payOrder = payOrderService.getOrder(vipOrder.getPayOrderId());
        }
        if (payOrder != null && PayOrderStatusEnum.isSuccess(payOrder.getStatus())) {
            activateMembership(vipOrder, payOrder);
        }
        // 原逻辑（依赖本表 status）：if (Objects.equals(vipOrder.getStatus(), WAITING) && ...) { 同步渠道；
        // 成功则 activateMembership；已关闭则将本表 status 置为 CLOSED；再重查本表 }
        GtnesVipVO.StatusResp memberStatus = getStatus(new GtnesVipVO.StatusReq()
                .setDeviceFingerprint(vipOrder.getDeviceFingerprint())
                .setAppName(vipOrder.getAppName()));
        GtnesVipVO.OrderStatusResp resp = new GtnesVipVO.OrderStatusResp();
        resp.setMerchantOrderId(merchantOrderId);
        resp.setStatus(payOrder == null ? PayOrderStatusEnum.WAITING.getStatus() : payOrder.getStatus());
        resp.setPaid(payOrder != null && PayOrderStatusEnum.isSuccess(payOrder.getStatus()));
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
     * 幂等开通会员（【2026-12-29 修复】幂等守卫改为"按订单维度的激活标记"）：
     * 激活前先对本订单原子置位 activate_time（NULL → NOW），置位失败（0 行）说明该订单已激活过，幂等返回。
     *
     * 原守卫（已废弃，注释保留）依赖 pay_order.id 全局单调递增做新旧判断——支付单表数据被清空/回档
     * 导致支付单编号回退时，新支付会被误判为旧订单回调重放而跳过开通（钱已付、会员未开通）：
     * if (member != null && member.getPayOrderId() != null
     *         && member.getPayOrderId() >= payOrder.getId()) { return; }
     *
     * 按订单标记的幂等同时天然防住旧订单回调延迟重放的二次续期（旧订单 activate_time 已置位）；
     * 回调与客户端轮询并发触发时，原子 UPDATE 保证仅一方置位成功，双方读取同一 member 基准计算续期，结果一致；
     * 并发首开时唯一索引(设备+软件)兜底，后到的一方插入失败由通知任务重试后幂等返回。
     */
    private void activateMembership(GtnesVipOrderDO vipOrder, PayOrderDO payOrder) {
        // 1. 按订单维度抢占激活标记（原子：仅 activate_time 为 NULL 的行可置位）
        int claimed = orderMapper.update(null, new LambdaUpdateWrapper<GtnesVipOrderDO>()
                .set(GtnesVipOrderDO::getActivateTime, LocalDateTime.now())
                .eq(GtnesVipOrderDO::getId, vipOrder.getId())
                .isNull(GtnesVipOrderDO::getActivateTime));
        if (claimed == 0) {
            return; // 该订单已激活过，幂等返回
        }
        LocalDateTime now = LocalDateTime.now();
        // 会员身份 = 设备指纹 + 软件名称：同一设备不同软件各自开通，互不影响；仅同软件再次购买时续期
        GtnesVipMemberDO member = memberMapper.selectByFingerprintAndApp(
                vipOrder.getDeviceFingerprint(), vipOrder.getAppName());
        LocalDateTime baseTime = member != null && member.getExpireTime() != null
                && member.getExpireTime().isAfter(now) ? member.getExpireTime() : now;
        int validDays = vipOrder.getValidDays() == null || vipOrder.getValidDays() < 0
                ? LONG_TERM_VALID_DAYS : vipOrder.getValidDays();
        // 【2026-12-28 改】次数叠加：再次购买时总次数在原有基础上累加新套餐次数，已用次数保留不清零
        // （原逻辑为 .totalQuota(新套餐次数) + .usedQuota(0) 的重置方式，且客户端上报"只增不减"会导致重置被回写，
        //  恢复方式：将下方 newTotal 计算改回直接取新套餐次数，并在 builder 中固定 usedQuota(0)）
        // 任一方为不限次(-1)时结果仍为不限次；新记录（首开）无旧次数，直接取新套餐次数
        int newTotal = vipOrder.getQuota() == null ? -1 : vipOrder.getQuota();
        if (member != null) {
            Integer oldTotal = member.getTotalQuota();
            if (oldTotal == null || oldTotal == -1 || newTotal == -1) {
                newTotal = -1;
            } else {
                newTotal = oldTotal + newTotal;
            }
        }
        GtnesVipMemberDO memberDO = GtnesVipMemberDO.builder()
                .deviceFingerprint(vipOrder.getDeviceFingerprint())
                .appName(vipOrder.getAppName())
                .appType(vipOrder.getAppType())
                .packageId(vipOrder.getPackageId())
                .packageName(vipOrder.getPackageName())
                .totalQuota(newTotal)
                // 首开从 0 开始；续期保留旧已用次数（写入原值，等效于不修改）
                .usedQuota(member == null ? 0
                        : (member.getUsedQuota() == null ? 0 : member.getUsedQuota()))
                .expireTime(baseTime.plusDays(validDays))
                .payOrderId(payOrder.getId())
                // 续期时总次数发生变化，递增版本号让客户端下次同步以云端总次数为准
                .quotaVersion(member == null ? null
                        : (member.getQuotaVersion() == null ? 1 : member.getQuotaVersion() + 1))
                .build();
        if (member == null) {
            // 该设备 + 该软件首笔订单：新建独立会员记录
            memberMapper.insert(memberDO);
        } else {
            // 同设备同软件再次购买：在剩余有效期基础上续期
            memberDO.setId(member.getId());
            memberMapper.updateById(memberDO);
        }
        log.info("[activateMembership][设备({}) 软件({}) 开通套餐({}) 总次数({}) 已用次数({}) 到期时间({})]",
                vipOrder.getDeviceFingerprint(), vipOrder.getAppName(), vipOrder.getPackageName(),
                memberDO.getTotalQuota(), memberDO.getUsedQuota(), memberDO.getExpireTime());
    }

}
