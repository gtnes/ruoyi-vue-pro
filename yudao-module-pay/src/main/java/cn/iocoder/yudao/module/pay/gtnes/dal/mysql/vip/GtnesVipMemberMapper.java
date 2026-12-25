package cn.iocoder.yudao.module.pay.gtnes.dal.mysql.vip;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.pay.gtnes.dal.dataobject.vip.GtnesVipMemberDO;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;
import java.util.List;

/** 会员权益 Mapper */
@Mapper
public interface GtnesVipMemberMapper extends BaseMapperX<GtnesVipMemberDO> {

    /**
     * 按设备指纹 + 软件名称查询会员记录。
     * 会员身份 = 设备指纹 + 软件名称：同一设备不同软件各自独立开通会员，互不影响。
     */
    default GtnesVipMemberDO selectByFingerprintAndApp(String deviceFingerprint, String appName) {
        return selectOne(new LambdaQueryWrapperX<GtnesVipMemberDO>()
                .eq(GtnesVipMemberDO::getDeviceFingerprint, deviceFingerprint)
                .eq(GtnesVipMemberDO::getAppName, StrUtil.blankToDefault(appName, "")));
    }

    /**
     * 原子扣减一次使用次数（CAS）：
     * 仅当未过期、且总次数不限或已用次数小于总次数时，used_quota + 1。
     *
     * @return 影响行数：1=扣减成功，0=次数已用尽或已过期/不存在
     */
    default int consumeQuota(String deviceFingerprint, String appName, LocalDateTime now) {
        return update(null, new LambdaUpdateWrapper<GtnesVipMemberDO>()
                .setIncrBy(GtnesVipMemberDO::getUsedQuota, 1)
                .eq(GtnesVipMemberDO::getDeviceFingerprint, deviceFingerprint)
                .eq(GtnesVipMemberDO::getAppName, StrUtil.blankToDefault(appName, ""))
                .gt(GtnesVipMemberDO::getExpireTime, now)
                .and(w -> w.isNull(GtnesVipMemberDO::getTotalQuota)
                        .or().lt(GtnesVipMemberDO::getTotalQuota, 0)
                        .or().apply("used_quota < total_quota")));
    }

    /**
     * 同步本地累计已用次数（离线扣次后联网上报，幂等且只增不减）：
     * used_quota = GREATEST(IFNULL(used_quota, 0), 客户端上报的累计已用次数)。
     *
     * @return 影响行数
     */
    default int syncUsedQuota(String deviceFingerprint, String appName, int usedQuota) {
        return update(null, new LambdaUpdateWrapper<GtnesVipMemberDO>()
                .setSql("used_quota = GREATEST(IFNULL(used_quota, 0), " + usedQuota + ")")
                .eq(GtnesVipMemberDO::getDeviceFingerprint, deviceFingerprint)
                .eq(GtnesVipMemberDO::getAppName, StrUtil.blankToDefault(appName, "")));
    }

    /** 管理后台查询会员列表（按设备指纹/套餐名/软件名模糊筛选，最近更新在前） */
    default List<GtnesVipMemberDO> selectMemberList(String deviceFingerprint, String packageName, String appName) {
        return selectList(new LambdaQueryWrapperX<GtnesVipMemberDO>()
                .likeIfPresent(GtnesVipMemberDO::getDeviceFingerprint, deviceFingerprint)
                .likeIfPresent(GtnesVipMemberDO::getPackageName, packageName)
                .likeIfPresent(GtnesVipMemberDO::getAppName, appName)
                .orderByDesc(GtnesVipMemberDO::getUpdateTime)
                .orderByDesc(GtnesVipMemberDO::getId));
    }

    /** 管理后台补次：总次数 +count（仅对有限次数生效），并递增版本号 */
    default int addTotalQuota(Long id, int count) {
        return update(null, new LambdaUpdateWrapper<GtnesVipMemberDO>()
                .setSql("total_quota = total_quota + " + count)
                .setIncrBy(GtnesVipMemberDO::getQuotaVersion, 1)
                .eq(GtnesVipMemberDO::getId, id)
                .ge(GtnesVipMemberDO::getTotalQuota, 0));
    }

    /** 管理后台重置已用次数为 0，并递增版本号 */
    default int resetUsedQuota(Long id) {
        return update(null, new LambdaUpdateWrapper<GtnesVipMemberDO>()
                .set(GtnesVipMemberDO::getUsedQuota, 0)
                .setIncrBy(GtnesVipMemberDO::getQuotaVersion, 1)
                .eq(GtnesVipMemberDO::getId, id));
    }

}
