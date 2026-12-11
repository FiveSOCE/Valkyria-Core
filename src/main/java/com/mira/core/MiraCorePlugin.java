package com.mira.core;

import com.mira.core.api.*;
import com.mira.core.listener.CoreBossBarListener;
import com.mira.core.listener.CoreMaintenanceListener;
import com.mira.core.listener.CoreMotdListener;
import com.mira.core.listener.CoreProfileListener;
import com.mira.core.listener.CoreRewardGuiListener;
import com.mira.core.listener.CoreConsumableCooldownListener;
import com.mira.core.gui.CoreRewardGui;
import com.mira.core.service.*;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

/** Legacy Java API entry point retained for already-compiled Mira integrations. */
public class MiraCorePlugin extends JavaPlugin {
    private CoreMessageService messageService;
    private CoreServiceRegistry serviceRegistry;
    private CoreCooldownService cooldownService;
    private CoreModuleRegistry moduleRegistry;
    private CoreStartupReport startupReport;
    private CorePlayerProfileService profileService;
    private CoreNotificationService notificationService;
    private CoreAuditService auditService;
    private CorePaginationService paginationService;
    private CorePermissionDebugService permissionDebugService;
    private CoreMilestoneService milestoneService;
    private CoreBossBarService bossBarService;
    private CoreMaintenanceService maintenanceService;
    private CoreMotdService motdService;
    private CoreUpdateService updateService;
    private CoreRewardService rewardService;
    private CoreRewardGui rewardGui;
    private CoreEssentialsPresentationService essentialsPresentation;
    private CoreStarterGuideService starterGuideService;
    private CoreFixService fixService;
    private CorePlayerJoinService playerJoinService;
    private MiraCoreApiImpl api;
    private com.valkyria.core.SeasonalPlayerReset seasonalReset;

    @Override
    public void onEnable() {
        ValkyriaDataMigration.migrate(this);
        saveDefaultConfig();
        if (getConfig().getBoolean("console.startup-summary", true)) {
            startupReport = new CoreStartupReport(this);
            startupReport.install();
        }
        seasonalReset = new com.valkyria.core.SeasonalPlayerReset(this);
        getServer().getPluginManager().registerEvents(seasonalReset, this);

        messageService = new CoreMessageService(this);
        serviceRegistry = new CoreServiceRegistry();
        cooldownService = new CoreCooldownService();
        moduleRegistry = new CoreModuleRegistry();
        profileService = new CorePlayerProfileService(this);
        notificationService = new CoreNotificationService();
        auditService = new CoreAuditService(this);
        paginationService = new CorePaginationService();
        permissionDebugService = new CorePermissionDebugService();
        milestoneService = new CoreMilestoneService(this);
        bossBarService = new CoreBossBarService();
        maintenanceService = new CoreMaintenanceService(this, auditService);
        motdService = new CoreMotdService(this, maintenanceService);
        updateService = new CoreUpdateService(this, moduleRegistry);
        rewardService = new CoreRewardService(this, auditService);
        rewardGui = new CoreRewardGui(rewardService, messageService);
        essentialsPresentation = new CoreEssentialsPresentationService(this);
        starterGuideService = new CoreStarterGuideService(this, messageService);
        fixService = new CoreFixService(this, messageService);
        playerJoinService = new CorePlayerJoinService(this);

        api = new MiraCoreApiImpl(getPluginMeta().getVersion(), messageService, serviceRegistry, cooldownService, moduleRegistry,
                profileService, notificationService, auditService, paginationService, permissionDebugService, milestoneService,
                bossBarService, maintenanceService, updateService, rewardService);
        CoreDiagnostics diagnostics = new CoreDiagnostics(this, api, serviceRegistry, cooldownService, moduleRegistry);
        api.diagnostics(diagnostics);

        getServer().getServicesManager().register(MiraCore.class, api, this, ServicePriority.Normal);
        serviceRegistry.register(MiraCore.class, api);
        serviceRegistry.register(PlayerProfileService.class, profileService);
        serviceRegistry.register(NotificationService.class, notificationService);
        serviceRegistry.register(AuditService.class, auditService);
        serviceRegistry.register(PaginationService.class, paginationService);
        serviceRegistry.register(PermissionDebugService.class, permissionDebugService);
        serviceRegistry.register(MilestoneService.class, milestoneService);
        serviceRegistry.register(BossBarService.class, bossBarService);
        serviceRegistry.register(MaintenanceService.class, maintenanceService);
        serviceRegistry.register(UpdateService.class, updateService);
        serviceRegistry.register(RewardService.class, rewardService);
        moduleRegistry.register(this, "ValkyriaCore");

        getServer().getPluginManager().registerEvents(new CoreProfileListener(profileService), this);
        getServer().getPluginManager().registerEvents(new CoreBossBarListener(bossBarService), this);
        getServer().getPluginManager().registerEvents(new CoreMaintenanceListener(maintenanceService), this);
        getServer().getPluginManager().registerEvents(new CoreMotdListener(motdService), this);
        getServer().getPluginManager().registerEvents(new CoreRewardGuiListener(rewardService, messageService, rewardGui), this);
        getServer().getPluginManager().registerEvents(new CoreConsumableCooldownListener(this), this);
        getServer().getPluginManager().registerEvents(starterGuideService, this);
        getServer().getPluginManager().registerEvents(fixService, this);
        getServer().getPluginManager().registerEvents(playerJoinService, this);
        getServer().getScheduler().runTaskTimer(this, maintenanceService::tick, 20L, 20L);
        for (Player player : getServer().getOnlinePlayers()) profileService.touch(player.getUniqueId(), player.getName(), true);

        MiraCoreCommand executor = new MiraCoreCommand(this);
        PluginCommand command = getCommand("valkyriacore");
        if (command == null) throw new IllegalStateException("valkyriacore command is missing from plugin.yml");
        command.setExecutor(executor);
        command.setTabCompleter(executor);

        CorePlayerRewardCommand playerRewards = new CorePlayerRewardCommand(rewardService, messageService, rewardGui);
        PluginCommand rewardsCommand = getCommand("rewards");
        PluginCommand claimCommand = getCommand("claim");
        if (rewardsCommand == null || claimCommand == null) throw new IllegalStateException("reward commands are missing from plugin.yml");
        rewardsCommand.setExecutor(playerRewards);
        claimCommand.setExecutor(playerRewards);

        PluginCommand guidesCommand = getCommand("guides");
        if (guidesCommand == null) throw new IllegalStateException("guides command is missing from plugin.yml");
        guidesCommand.setExecutor(starterGuideService);

        PluginCommand fixCommand = getCommand("fix");
        if (fixCommand == null) throw new IllegalStateException("fix command is missing from plugin.yml");
        fixCommand.setExecutor(fixService);

        if (getServer().getPluginManager().getPlugin("MOTD") != null) {
            getLogger().warning("A separate plugin named MOTD is installed. ValkyriaCore now owns the server-list MOTD; remove the old MOTD JAR to avoid competing ping listeners.");
        }

        if (startupReport != null) {
            // ServerLoadEvent occurs after plugin enablement; one tick later allows startup callbacks to finish.
            getServer().getPluginManager().registerEvents(new org.bukkit.event.Listener() {
                @org.bukkit.event.EventHandler
                public void loaded(org.bukkit.event.server.ServerLoadEvent event) {
                    if (startupReport != null) getServer().getScheduler().runTask(MiraCorePlugin.this, MiraCorePlugin.this::finishStartup);
                }
            }, this);
            // Bounded fallback for reloads or hosts not delivering ServerLoadEvent.
            getServer().getScheduler().runTaskLater(this, this::finishStartup, 100L);
        }
        getServer().getScheduler().runTask(this, () -> {
            playerJoinService.syncStartingGroupAccess();
            if (essentialsPresentation.sync(true) && startupReport == null) {
                getLogger().info("EssentialsX presentation bridge ready: " + essentialsPresentation.status());
            }
        });
        if (startupReport == null) {
            getLogger().info("ValkyriaCore v" + api.version() + " enabled. Shared suite services registered.");
            if (getConfig().getBoolean("diagnostics.startup-check", true)) {
                getServer().getScheduler().runTask(this, () -> {
                    DiagnosticReport report = api.runDiagnostics();
                    getLogger().log(report.passed() ? java.util.logging.Level.INFO : java.util.logging.Level.WARNING,
                        "Startup diagnostics: " + report.passedCount() + "/" + report.checks().size() + " checks passed.");
                });
            }
        }
    }

    private void finishStartup() {
        CoreStartupReport report = startupReport;
        if (report == null) return;
        startupReport = null;
        try {
            DiagnosticReport diagnostics = getConfig().getBoolean("diagnostics.startup-check", true) ? api.runDiagnostics() : null;
            report.finish(moduleRegistry, diagnostics, essentialsPresentation.status());
        } finally {
            report.close();
        }
    }

    @Override
    public void onDisable() {
        if (startupReport != null) { startupReport.close(); startupReport = null; }
        if (api != null) getServer().getServicesManager().unregister(MiraCore.class, api);
        if (serviceRegistry != null && api != null) serviceRegistry.unregister(MiraCore.class, api);
        if (cooldownService != null) cooldownService.clearAll();
        if (bossBarService != null) bossBarService.shutdown();
        if (rewardService != null) rewardService.saveAll();
        if (moduleRegistry != null) moduleRegistry.unregister(this);
        if (profileService != null) {
            for (Player player : getServer().getOnlinePlayers()) profileService.touch(player.getUniqueId(), player.getName(), false);
        }
    }

    /** Shared explicit server spawn; never guesses a destination from world order. */
    public org.bukkit.Location configuredSpawn(){
        var section=getConfig().getConfigurationSection("shared-spawn");
        if(section==null)return null;
        var world=org.bukkit.Bukkit.getWorld(section.getString("world",""));
        if(world==null||!section.isDouble("x")&&!section.isInt("x")||!section.contains("y")||!section.contains("z"))return null;
        double x=section.getDouble("x"),y=section.getDouble("y"),z=section.getDouble("z");
        if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)||y<world.getMinHeight()||y>=world.getMaxHeight())return null;
        return new org.bukkit.Location(world,x,y,z,(float)section.getDouble("yaw"),(float)section.getDouble("pitch"));
    }
    public MiraCoreApiImpl api() { return api; }
    public MessageService messages() { return messageService; }
    public MaintenanceService maintenance() { return maintenanceService; }
    public UpdateService updates() { return updateService; }
    public RewardService rewards() { return rewardService; }
    public CoreEssentialsPresentationService essentialsPresentation() { return essentialsPresentation; }
    public void reloadCoreConfiguration() {
        reloadConfig();
        messageService.reload();
        if (maintenanceService != null) maintenanceService.reload();
        if (motdService != null) motdService.reload();
        if (rewardService != null) rewardService.reloadClaimCodes();
        if (essentialsPresentation != null) essentialsPresentation.sync(true);
        if (playerJoinService != null) playerJoinService.syncStartingGroupAccess();
    }
    public void validateSeasonReset(String target,String season)throws Exception { seasonalReset.validate(target,season); }
    public void resetSeasonData(String target,String season)throws Exception { seasonalReset.reset(target,season); }
}
