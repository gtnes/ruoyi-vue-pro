package cn.iocoder.yudao.module.pay.gtnes.controller.admin.vip;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.common.util.servlet.ServletUtils;
import cn.iocoder.yudao.module.pay.api.notify.dto.PayOrderNotifyReqDTO;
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
 * 会员通用功能 Controller
 *
 * 桌面端接口使用 @PermitAll：无登录态，身份由 deviceFingerprint 识别，
 * 需携带 header tenant-id；支付回调由 pay_app.order_notify_url 触发。
 */
@Tag(name = "管理后台 - 会员通用功能")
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

    @PostMapping("/order/create")
    @Operation(summary = "创建会员订单并获取扫码支付内容")
    @PermitAll
    public CommonResult<GtnesVipVO.OrderCreateResp> createOrder(
            @Valid @RequestBody GtnesVipVO.OrderCreateReq reqVO, HttpServletRequest request) {
        return success(vipService.createOrder(reqVO, ServletUtils.getClientIP(request)));
    }

    @GetMapping("/order/status")
    @Operation(summary = "查询会员订单支付状态（主动同步）")
    @PermitAll
    public CommonResult<GtnesVipVO.OrderStatusResp> getOrderStatus(
            @RequestParam("merchantOrderId") String merchantOrderId,
            @RequestParam(value = "payOrderId", required = false) Long payOrderId) {
        return success(vipService.getOrderStatus(merchantOrderId, payOrderId));
    }

    @PostMapping("/pay-notify")
    @Operation(summary = "会员支付结果回调（由 pay_app.order_notify_url 调用）")
    @PermitAll
    public CommonResult<Boolean> payNotify(@Valid @RequestBody PayOrderNotifyReqDTO reqDTO) {
        return success(vipService.handlePayNotify(reqDTO));
    }

    // ========== 管理后台套餐维护 ==========

    @GetMapping("/admin/packages")
    @Operation(summary = "获得全部会员套餐（管理后台）")
    @PreAuthorize("@ss.hasPermission('pay:vip-package:query')")
    public CommonResult<List<GtnesVipPackageDO>> getAdminPackages() {
        return success(vipService.getAllPackages());
    }

    @PostMapping("/admin/package/save")
    @Operation(summary = "新增或更新会员套餐（管理后台）")
    @PreAuthorize("@ss.hasPermission('pay:vip-package:save')")
    public CommonResult<Long> savePackage(@Valid @RequestBody GtnesVipVO.PackageSaveReq reqVO) {
        return success(vipService.savePackage(reqVO));
    }

    @DeleteMapping("/admin/package/delete")
    @Operation(summary = "删除会员套餐（管理后台）")
    @PreAuthorize("@ss.hasPermission('pay:vip-package:delete')")
    public CommonResult<Boolean> deletePackage(@RequestParam("id") Long id) {
        vipService.deletePackage(id);
        return success(true);
    }

}
