package cn.iocoder.yudao.module.pay.gtnes.controller.admin.vip;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.common.util.servlet.ServletUtils;
import cn.iocoder.yudao.module.pay.api.notify.dto.PayOrderNotifyReqDTO;
import cn.iocoder.yudao.module.pay.api.notify.dto.PayRefundNotifyReqDTO;
import cn.iocoder.yudao.module.pay.gtnes.controller.admin.vip.vo.GtnesVipVO;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip.GtnesVipPackageDO;
import cn.iocoder.yudao.module.pay.gtnes.service.vip.GtnesVipService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.annotation.security.PermitAll;
import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * PC 软件会员通用功能 Controller
 *
 * 管理后台入口：基础设施 -> PC软件管理 -> 会员套餐 / 会员管理。
 * 桌面端接口使用 @PermitAll：无登录态，身份由 deviceFingerprint 识别，
 * 需携带 header tenant-id；支付回调由 pay_app.order_notify_url 触发。
 */
@Tag(name = "管理后台 - PC 软件会员通用功能")
@RestController
@RequestMapping("/pay/vip")
@Validated
public class GtnesVipController {

    @Resource
    private GtnesVipService vipService;

    // ========== 桌面端公共接口 ==========

    @GetMapping("/packages")
    @Operation(summary = "获得指定分类下启用的会员套餐列表")
    @PermitAll
    public CommonResult<List<GtnesVipVO.PackageResp>> getPackages(
            @RequestParam("category") @NotBlank(message = "分类不能为空") String category) {
        return success(BeanUtils.toBean(vipService.getEnabledPackages(category), GtnesVipVO.PackageResp.class));
    }

    @PostMapping("/status")
    @Operation(summary = "查询设备会员状态")
    @PermitAll
    public CommonResult<GtnesVipVO.StatusResp> getStatus(@Valid @RequestBody GtnesVipVO.StatusReq reqVO) {
        return success(vipService.getStatus(reqVO));
    }

    @PostMapping("/quota/sync")
    @Operation(summary = "同步本地累计已用次数（离线扣次后联网上报）")
    @PermitAll
    public CommonResult<GtnesVipVO.StatusResp> syncQuota(@Valid @RequestBody GtnesVipVO.QuotaSyncReq reqVO) {
        return success(vipService.syncQuota(reqVO));
    }

    @PostMapping("/order/create")
    @Operation(summary = "创建会员订单并获取扫码支付内容")
    @PermitAll
    public CommonResult<GtnesVipVO.OrderCreateResp> createOrder(
            @Valid @RequestBody GtnesVipVO.OrderCreateReq reqVO, HttpServletRequest request) {
        return success(vipService.createOrder(reqVO, ServletUtils.getClientIP(request)));
    }

    @GetMapping("/pay-channels")
    @Operation(summary = "获得会员支付应用当前启用的支付渠道编码列表（客户端据此展示支付方式）")
    @PermitAll
    public CommonResult<List<String>> getPayChannels() {
        return success(vipService.getEnabledPayChannelCodes());
    }

    @GetMapping("/order/status")
    @Operation(summary = "查询会员订单支付状态（主动同步）")
    @PermitAll
    public CommonResult<GtnesVipVO.OrderStatusResp> getOrderStatus(
            @RequestParam("merchantOrderId") String merchantOrderId,
            @RequestParam(value = "payOrderId", required = false) Long payOrderId) {
        return success(vipService.getOrderStatus(merchantOrderId, payOrderId));
    }

    @GetMapping("/order/list")
    @Operation(summary = "查询某设备某软件的已支付订单列表（桌面端个人中心展示）")
    @PermitAll
    public CommonResult<List<GtnesVipVO.ClientOrderResp>> getClientPaidOrders(
            @RequestParam("deviceFingerprint") @NotBlank(message = "设备指纹不能为空") String deviceFingerprint,
            @RequestParam(value = "appName", required = false) String appName) {
        return success(vipService.getClientPaidOrders(deviceFingerprint, appName));
    }

    @PostMapping("/pay-notify")
    @Operation(summary = "会员支付结果回调（由 pay_app.order_notify_url 调用）")
    @PermitAll
    public CommonResult<Boolean> payNotify(@Valid @RequestBody PayOrderNotifyReqDTO reqDTO) {
        return success(vipService.handlePayNotify(reqDTO));
    }

    // ========== 管理后台：PC 软件会员套餐维护（菜单：PC软件管理 -> 会员套餐） ==========

    @GetMapping("/admin/packages")
    @Operation(summary = "获得全部 PC 软件会员套餐（管理后台）")
    @PreAuthorize("@ss.hasPermission('pay:vip-package:query')")
    public CommonResult<List<GtnesVipPackageDO>> getAdminPackages() {
        return success(vipService.getAllPackages());
    }

    @PostMapping("/admin/package/save")
    @Operation(summary = "新增或更新 PC 软件会员套餐（管理后台）")
    @PreAuthorize("@ss.hasPermission('pay:vip-package:save')")
    public CommonResult<Long> savePackage(@Valid @RequestBody GtnesVipVO.PackageSaveReq reqVO) {
        return success(vipService.savePackage(reqVO));
    }

    @DeleteMapping("/admin/package/delete")
    @Operation(summary = "删除 PC 软件会员套餐（管理后台）")
    @PreAuthorize("@ss.hasPermission('pay:vip-package:delete')")
    public CommonResult<Boolean> deletePackage(@RequestParam("id") Long id) {
        vipService.deletePackage(id);
        return success(true);
    }

    // ========== 管理后台：PC 软件会员管理（菜单：PC软件管理 -> 会员管理） ==========

    @GetMapping("/admin/members")
    @Operation(summary = "获得 PC 软件会员列表（管理后台）")
    @PreAuthorize("@ss.hasPermission('pay:vip-member:query')")
    public CommonResult<List<GtnesVipVO.MemberRespVO>> getAdminMembers(@Valid GtnesVipVO.MemberPageReqVO reqVO) {
        return success(vipService.getAdminMembers(reqVO));
    }

    /**
     * 【已停用 2026-12-25】补次/重置端点，已合并为 /admin/member/manage（实现类与 Controller 均保留注释可恢复）
     */
    // @PostMapping("/admin/member/quota-adjust")
    // @Operation(summary = "手动补次或重置 PC 软件会员已用次数（管理后台）")
    // @PreAuthorize("@ss.hasPermission('pay:vip-member:update')")
    // public CommonResult<Boolean> adjustMemberQuota(@Valid @RequestBody GtnesVipVO.MemberQuotaAdjustReq reqVO) {
    //     vipService.adjustMemberQuota(reqVO);
    //     return success(true);
    // }

    @PostMapping("/admin/member/manage")
    @Operation(summary = "管理 PC 软件会员：修改总次数/已用次数/备注（管理后台）")
    @PreAuthorize("@ss.hasPermission('pay:vip-member:update')")
    public CommonResult<Boolean> manageMember(@Valid @RequestBody GtnesVipVO.MemberManageReq reqVO) {
        vipService.manageMember(reqVO);
        return success(true);
    }

    @GetMapping("/admin/order-records")
    @Operation(summary = "分页获得某设备的 PC 软件会员订单记录（管理后台）")
    @PreAuthorize("@ss.hasPermission('pay:vip-order:query')")
    public CommonResult<PageResult<GtnesVipVO.OrderRecordRespVO>> getAdminOrderRecords(@Valid GtnesVipVO.OrderRecordPageReqVO reqVO) {
        return success(vipService.getAdminOrderRecords(reqVO));
    }

    @GetMapping("/admin/order-records/statistics")
    @Operation(summary = "统计某设备的已支付订单数与已支付总金额（管理后台）")
    @PreAuthorize("@ss.hasPermission('pay:vip-order:query')")
    public CommonResult<GtnesVipVO.OrderRecordStatisticsRespVO> getAdminOrderRecordStatistics(
            @RequestParam("deviceFingerprint") @NotBlank(message = "设备指纹不能为空") String deviceFingerprint) {
        return success(vipService.getAdminOrderRecordStatistics(deviceFingerprint));
    }

    @PostMapping("/admin/order/refund")
    @Operation(summary = "发起 PC 软件会员订单全额退款（管理后台，权益需人工调整）")
    @PreAuthorize("@ss.hasPermission('pay:vip-order:refund')")
    public CommonResult<Boolean> refundAdminOrder(@Valid @RequestBody GtnesVipVO.OrderRefundReq reqVO,
                                                  HttpServletRequest request) {
        vipService.refundAdminOrder(reqVO, ServletUtils.getClientIP(request));
        return success(true);
    }

    @PostMapping("/refund-notify")
    @Operation(summary = "会员订单退款结果回调（由 pay_app.refund-notify-url 调用）")
    @PermitAll
    public CommonResult<Boolean> refundNotify(@Valid @RequestBody PayRefundNotifyReqDTO reqDTO) {
        return success(vipService.handleRefundNotify(reqDTO));
    }

}
