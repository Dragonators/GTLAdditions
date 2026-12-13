package com.gtladd.gtladditions.client.render.gl

import com.gtladd.gtladditions.GTLAdditions
import dev.toma.configuration.Configuration
import dev.toma.configuration.config.Config
import dev.toma.configuration.config.Configurable
import dev.toma.configuration.config.format.ConfigFormats
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent

@OnlyIn(Dist.CLIENT)
@Config(id = "gtladditions-client", group = GTLAdditions.MOD_ID)
@Config.NoAutoSync
internal class RenderConfig {
    enum class Profile { AUTO, COMPATIBILITY }
    enum class Option { ON, OFF }
    enum class Limit { NATIVE, CORE_45, CORE_43, CORE_33 }

    @Configurable
    @Configurable.Comment(
        "修改后需重启客户端生效。",
        "AUTO：按当前显卡能力自动启用最佳渲染路径；COMPATIBILITY：兼容模式，遇到驱动报错、黑屏或特效异常时可尝试切换至此档。"
    )
    @JvmField
    var profile = Profile.AUTO

    @Configurable
    @Configurable.Comment("底层 OpenGL 特性与排障选项（修改后需重启客户端生效），一般情况下保持默认即可。")
    @JvmField
    var advanced = Advanced()

    class Advanced {
        @Configurable
        @Configurable.Comment("使用计算着色器预生成猎光号空间站的聚变与等离子三维体积场。设为 OFF 后改为绘制时实时计算，可节省显存占用。")
        @JvmField
        var lightHunterCompute = Option.ON

        @Configurable
        @Configurable.Comment("未开启光影且显卡支持时，将新版宇宙之心球壳合并绘制以降低 CPU 调用开销。")
        @JvmField
        var shellMultiDraw = Option.ON

        @Configurable
        @Configurable.Comment("支持 OpenGL 4.5 或 ARB_direct_state_access 时直接按句柄创建与写入缓冲区和纹理，减少全局状态绑定切换。")
        @JvmField
        var directStateAccess = Option.ON

        @Configurable
        @Configurable.Comment("支持 OpenGL 4.3 或 ARB_copy_image 时直接复制同格式场景深度纹理（同时规避部分显卡驱动的打包浮点深度损坏问题）。")
        @JvmField
        var copyImage = Option.ON

        @Configurable
        @Configurable.Comment("支持 OpenGL 4.2 或 ARB_texture_storage 时为固定尺寸特效贴图一次性分配不可变显存。")
        @JvmField
        var textureStorage = Option.ON

        @Configurable
        @Configurable.Comment("开发者选项：限制本模组可使用的最高 OpenGL 特性档位（NATIVE、CORE_45、CORE_43 或 CORE_33），正常游玩请保持 NATIVE。")
        @JvmField
        var capabilityLimit = Limit.NATIVE
    }

    companion object {
        val INSTANCE: RenderConfig by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
            Configuration.registerConfig(RenderConfig::class.java, ConfigFormats.yaml()).configInstance
        }
    }
}

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = GTLAdditions.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])
internal object RenderConfigInit {
    @SubscribeEvent
    @JvmStatic
    fun onConstruct(event: FMLConstructModEvent) {
        RenderConfig.INSTANCE
    }
}
