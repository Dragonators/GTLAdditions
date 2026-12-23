package com.gtladd.gtladditions.common.machine.multiblock.controller.module

import com.gregtechceu.gtceu.api.GTValues.MAX
import com.gregtechceu.gtceu.api.GTValues.V
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability
import com.gregtechceu.gtceu.api.gui.fancy.ConfiguratorPanel
import com.gregtechceu.gtceu.api.gui.fancy.IFancyConfigurator
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.api.machine.MetaMachine
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient
import com.gregtechceu.gtceu.common.data.GTMaterials
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder
import com.gregtechceu.gtceu.utils.FormattingUtil
import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.api.machine.logic.GTLAddMultipleWirelessRecipesLogic
import com.gtladd.gtladditions.api.machine.logic.UpkeepRecipeLogic
import com.gtladd.gtladditions.api.machine.trait.IWirelessNetworkEnergyHandler
import com.gtladd.gtladditions.api.machine.wireless.GTLAddWirelessWorkableElectricMultipleRecipesMachine
import com.gtladd.gtladditions.api.recipe.WirelessGTRecipe
import com.gtladd.gtladditions.common.data.ParallelData
import com.gtladd.gtladditions.common.data.StructureRenderType
import com.gtladd.gtladditions.common.machine.multiblock.controller.ArcanicAstrograph
import com.gtladd.gtladditions.common.machine.trait.StructureModifyTrait
import com.gtladd.gtladditions.common.recipe.GTLAddRecipesTypes
import com.gtladd.gtladditions.utils.ComponentExtensions.literal
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.gtladd.gtladditions.utils.recipe.RecipeCalculationHelper
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder
import it.unimi.dsi.fastutil.longs.LongBooleanPair
import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import org.gtlcore.gtlcore.api.machine.IGTLRenderDisabled
import org.gtlcore.gtlcore.api.machine.multiblock.IModularMachineModule
import org.gtlcore.gtlcore.api.recipe.IParallelLogic
import org.gtlcore.gtlcore.api.recipe.RecipeResult
import org.gtlcore.gtlcore.api.recipe.RecipeRunnerHelper.handleRecipeInputNocache
import org.gtlcore.gtlcore.api.recipe.RecipeRunnerHelper.matchRecipeInputNocache
import org.gtlcore.gtlcore.api.recipe.ingredient.LongIngredient

class ArcanicArmillary(holder: IMachineBlockEntity, vararg args: Any?) :
    GTLAddWirelessWorkableElectricMultipleRecipesMachine(holder, *args),
    IModularMachineModule<ArcanicAstrograph, ArcanicArmillary> {

    private var host: ArcanicAstrograph? = null
    private val structureModify = StructureModifyTrait(this, StructureRenderType.ARCANIC_ARMILLARY)

    @field:DescSynced
    var upkeepActive: Boolean = false
        private set

    override fun createRecipeLogic(vararg args: Any): RecipeLogic = ArcanicArmillaryLogic(this)

    override fun getRecipeLogic(): ArcanicArmillaryLogic = super.getRecipeLogic() as ArcanicArmillaryLogic

    override fun supportsConcurrentMode(): Boolean = false

    override fun needConfirmMEStock(): Boolean = true

    override fun getLimitedDuration(): Int = 200

    override fun getTheoreticalParallel(): Long = if (isFormed) host?.parallelAmount ?: 0L else 0L

    // ========================================
    // ArcanicAstrograph connection
    // ========================================

    override fun getHostPosition(): BlockPos? = null

    override fun setHostPosition(pos: BlockPos?) = Unit

    override fun getHost(): ArcanicAstrograph? = host

    override fun setHost(host: ArcanicAstrograph?) {
        this.host = host
    }

    override fun getHostType(): Class<ArcanicAstrograph> = ArcanicAstrograph::class.java

    override fun getHostScanPositions(): Array<BlockPos> =
        arrayOf(pos.relative(frontFacing.opposite, 22))

    override fun isValidHost(machine: MetaMachine?): Boolean =
        super.isValidHost(machine) && machine?.frontFacing == frontFacing

    override fun onConnected(host: ArcanicAstrograph) {
        recipeLogic.updateTickSubscription()
    }

    override fun onDisconnected() {
        recipeLogic.updateTickSubscription()
    }

    // ========================================
    // Structure & wireless upkeep lifecycle
    // ========================================

    override fun checkPattern(): Boolean = structureModify.checkPattern()

    override fun onUnload() {
        // Host sits 22 blocks behind; detach on partial chunk unload.
        removeFromHost(host)
        super.onUnload()
    }

    override fun onStructureFormed() {
        super.onStructureFormed()
        structureModify.form()
        if (!findAndConnectToHost()) removeFromHost(host)
    }

    override fun onStructureInvalid() {
        super.onStructureInvalid()
        setUpkeepActive(false)
        removeFromHost(host)
        structureModify.invalidate()
    }

    override fun onPartUnload() {
        super.onPartUnload()
        setUpkeepActive(false)
        removeFromHost(host)
    }

    override fun onMachineRemoved() {
        setUpkeepActive(false)
        removeFromHost(host)
        structureModify.restore()
    }

    override fun notifyStatusChanged(oldStatus: RecipeLogic.Status, newStatus: RecipeLogic.Status) {
        super.notifyStatusChanged(oldStatus, newStatus)
        if (newStatus == RecipeLogic.Status.SUSPEND || newStatus == RecipeLogic.Status.IDLE) setUpkeepActive(false)
    }

    override fun onWirelessNetworkBound() {
        recipeLogic.updateTickSubscription()
    }

    private fun setUpkeepActive(active: Boolean) {
        if (upkeepActive == active) return
        upkeepActive = active
        host?.recipeLogic?.updateTickSubscription()
    }

    // ========================================
    // Direct startup gas passthrough
    // ========================================

    fun consumeStartupGas(): Boolean =
        matchRecipeInputNocache(this, STARTUP_GAS_RECIPE) &&
            handleRecipeInputNocache(this, STARTUP_GAS_RECIPE)

    // ========================================
    // GUI
    // ========================================

    override fun addMachineModeDisplay(textList: MutableList<Component?>) {
        if (recipeLogic.duration > 0 && recipeLogic.lastRecipe?.id == UPKEEP_RECIPE.id) {
            textList.add("gtceu.gui.machinemode".toComponent("gtladditions.multiblock.arcanic_armillary.upkeep".toComponent).withStyle(ChatFormatting.AQUA))
        } else {
            super.addMachineModeDisplay(textList)
        }
    }

    override fun addParallelDisplay(textList: MutableList<Component?>) {
        val currentParallel = host?.parallelAmount ?: 0L
        textList.add(
            "gtceu.multiblock.parallel".toComponent(
                FormattingUtil.formatNumbers(currentParallel).literal.withStyle(ChatFormatting.GOLD)
            ).withStyle(ChatFormatting.GRAY)
        )
    }

    override fun addDisplayText(textList: MutableList<Component?>) {
        super.addDisplayText(textList)
        if (!isFormed) return

        textList.add(
            (if (isConnectedToHost) "tooltip.gtlcore.module_installed" else "tooltip.gtlcore.module_not_installed").toComponent
        )
        host?.let { connectedHost ->
            textList.add(
                "gtladditions.multiblock.arcanic_armillary.output_chance".toComponent(
                    (
                        FormattingUtil.DECIMAL_FORMAT_2F.format(
                            connectedHost.astralArrayCompression.compressedAstralArrayOutputChance * 100
                        ) + "%"
                        ).literal.withStyle(ChatFormatting.AQUA)
                )
            )
        }
    }

    override fun createConfigurators(): IFancyConfigurator? = null

    override fun attachConfigurators(configuratorPanel: ConfiguratorPanel) {
        super.attachConfigurators(configuratorPanel)
        IGTLRenderDisabled.attachConfigurator(configuratorPanel, this as IGTLRenderDisabled)
    }

    override fun getFieldHolder(): ManagedFieldHolder = MANAGED_FIELD_HOLDER

    companion object {
        val UPKEEP_EUT: Long = 16L * V[MAX]

        private val UPKEEP_RECIPE by lazy {
            GTLAddRecipesTypes.ARCANIC_ASTRAL_INJECTION.recipeBuilder(GTLAdditions.id("startup_gas"))
                .EUt(UPKEEP_EUT)
                .duration(UpkeepRecipeLogic.CYCLE_TICKS)
                .buildRawRecipe()
        }

        private val STARTUP_GAS_RECIPE: GTRecipe by lazy {
            GTRecipeBuilder.ofRaw()
                .inputFluids(FluidIngredient.of(GTMaterials.Hydrogen.getFluid(ArcanicAstrograph.STARTUP_GAS_REQUIRED)))
                .inputFluids(FluidIngredient.of(GTMaterials.Helium.getFluid(ArcanicAstrograph.STARTUP_GAS_REQUIRED)))
                .buildRawRecipe()
        }

        val MANAGED_FIELD_HOLDER: ManagedFieldHolder = ManagedFieldHolder(
            ArcanicArmillary::class.java,
            GTLAddWirelessWorkableElectricMultipleRecipesMachine.MANAGED_FIELD_HOLDER
        )

        class ArcanicArmillaryLogic(machine: ArcanicArmillary) : GTLAddMultipleWirelessRecipesLogic(machine) {
            private var injectionLookupPending = false

            override fun getMachine(): ArcanicArmillary = super.getMachine() as ArcanicArmillary

            override fun updateTickSubscription() {
                super.updateTickSubscription()
                injectionLookupPending = true
                val armillary = getMachine()
                if (armillary.upkeepActive) {
                    armillary.host?.recipeLogic?.updateTickSubscription()
                }
            }

            override fun getGTRecipe(): GTRecipe? {
                if (!machine.hasProxies() || getMachine().uuid == null) return null
                return findInjection() ?: UPKEEP_RECIPE
            }

            private fun findInjection(): GTRecipe? {
                injectionLookupPending = false
                recipeStatus = null

                val injection = if (getMachine().host?.isRunningAstralCompression() == true) super.getGTRecipe() else null
                val reason = recipeStatus?.reason()
                recipeStatus = if (injection == null && reason != null) {
                    RecipeResult.fail("gtladditions.recipe.fail.arcanic_armillary.injection_blocked".toComponent(reason))
                } else {
                    RecipeResult.SUCCESS
                }

                return injection
            }

            override fun handleRecipeWorking() {
                // A host or inventory change can start injection partway through an upkeep cycle.
                if (injectionLookupPending && lastRecipe?.id == UPKEEP_RECIPE.id) {
                    findInjection()?.let(::setupRecipe)
                }
                super.handleRecipeWorking()
            }

            override fun setupRecipe(recipe: GTRecipe) {
                // Core writes SUCCESS even for upkeep's empty inputs. Keep the injection result for the GUI.
                val injectionStatus = recipeStatus
                super.setupRecipe(recipe)
                if (recipe.id == UPKEEP_RECIPE.id && isWorking) recipeStatus = injectionStatus
            }

            override fun calculateParallels(): ParallelData? {
                val limit = getMachine().host?.parallelAmount ?: return null
                return RecipeCalculationHelper.calculateParallelsWithFairAllocation(
                    lookupRecipeIterator(),
                    limit
                ) { recipe -> LongBooleanPair.of(IParallelLogic.getParallel(machine, recipe, limit), true) }
            }

            override fun getWirelessRecipeEut(recipe: GTRecipe): Long = Long.MAX_VALUE

            override fun buildFinalWirelessRecipe(
                parallelData: ParallelData,
                wirelessTrait: IWirelessNetworkEnergyHandler
            ): WirelessGTRecipe? = super.buildFinalWirelessRecipe(parallelData, wirelessTrait)?.apply {
                val compression = getMachine().host?.astralArrayCompression
                val iterator = outputs[ItemRecipeCapability.CAP]?.listIterator() ?: return@apply
                while (iterator.hasNext()) {
                    val ingredient = ItemRecipeCapability.CAP.of(iterator.next().content)
                    val batches = when (ingredient) {
                        is LongIngredient -> ingredient.actualAmount
                        is SizedIngredient -> ingredient.amount.toLong()
                        else -> 1L
                    }
                    val count = compression?.calculateCompressionOutputs(batches) ?: 0L
                    if (count > 0L) {
                        val inner = if (ingredient is SizedIngredient) ingredient.inner else ingredient
                        iterator.set(RecipeCalculationHelper.guaranteedContent(LongIngredient.create(inner, count)))
                    } else {
                        iterator.remove()
                    }
                }
            }

            override fun handleTickRecipe(recipe: GTRecipe): GTRecipe.ActionResult {
                val armillary = getMachine()
                if (recipe.id == UPKEEP_RECIPE.id) {
                    val paid = armillary.selfWirelessNetworkTrait.consumeEnergy(-UPKEEP_EUT)
                    armillary.setUpkeepActive(paid)
                    return if (paid) {
                        GTRecipe.ActionResult.SUCCESS
                    } else {
                        recipeStatus = RecipeResult.SUCCESS
                        GTRecipe.ActionResult.fail(RecipeResult.FAIL_NO_ENOUGH_EU_IN::reason)
                    }
                }

                val result = super.handleTickRecipe(recipe)
                armillary.setUpkeepActive(result.isSuccess)
                return result
            }
        }
    }
}
