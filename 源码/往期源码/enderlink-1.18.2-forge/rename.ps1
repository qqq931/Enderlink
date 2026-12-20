$dst = 'C:\Users\36948\Doubao\chats\2026-12-19\new-chat\enderlink-1.18.2-forge\src\main\java'
$files = Get-ChildItem $dst -Recurse -Filter '*.java'

$imports = [ordered]@{
 'net.minecraft.entity.player.PlayerInventory'                 = 'net.minecraft.world.entity.player.Inventory'
 'net.minecraft.entity.player.ServerPlayerEntity'               = 'net.minecraft.server.level.ServerPlayer'
 'net.minecraft.entity.player.PlayerEntity'                     = 'net.minecraft.world.entity.player.Player'
 'net.minecraft.entity.Entity'                                  = 'net.minecraft.world.entity.Entity'
 'net.minecraft.inventory.container.ContainerType'              = 'net.minecraft.world.inventory.MenuType'
 'net.minecraft.inventory.container.Container'                  = 'net.minecraft.world.inventory.AbstractContainerMenu'
 'net.minecraft.inventory.container.Slot'                       = 'net.minecraft.world.inventory.Slot'
 'net.minecraft.inventory.IInventory'                           = 'net.minecraft.world.Container'
 'net.minecraft.inventory.Inventory'                            = 'net.minecraft.world.SimpleContainer'
 'net.minecraft.nbt.CompoundNBT'                                = 'net.minecraft.nbt.CompoundTag'
 'net.minecraft.nbt.ListNBT'                                    = 'net.minecraft.nbt.ListTag'
 'net.minecraft.item.ItemStack'                                 = 'net.minecraft.world.item.ItemStack'
 'net.minecraft.item.Item'                                      = 'net.minecraft.world.item.Item'
 'net.minecraft.block.Blocks'                                   = 'net.minecraft.world.level.block.Blocks'
 'net.minecraft.block.BlockState'                               = 'net.minecraft.world.level.block.state.BlockState'
 'net.minecraft.util.text.ITextComponent'                       = 'net.minecraft.network.chat.Component'
 'net.minecraft.util.text.IFormattableTextComponent'            = 'net.minecraft.network.chat.MutableComponent'
 'net.minecraft.util.text.TranslationTextComponent'             = 'net.minecraft.network.chat.TranslatableComponent'
 'net.minecraft.util.text.StringTextComponent'                  = 'net.minecraft.network.chat.TextComponent'
 'net.minecraft.util.text.TextComponentTranslation'             = 'net.minecraft.network.chat.TranslatableComponent'
 'net.minecraft.util.text.TextFormatting'                       = 'net.minecraft.ChatFormatting'
 'net.minecraft.util.math.BlockPos'                             = 'net.minecraft.core.BlockPos'
 'net.minecraft.util.registry.Registry'                         = 'net.minecraft.core.Registry'
 'net.minecraft.util.ResourceLocation'                          = 'net.minecraft.resources.ResourceLocation'
 'net.minecraft.util.SoundEvents'                               = 'net.minecraft.sound.SoundEvents'
 'net.minecraft.util.Hand'                                      = 'net.minecraft.world.InteractionHand'
 'net.minecraft.util.math.vector.Vector3d'                      = 'net.minecraft.world.phys.Vec3'
 'net.minecraft.world.World'                                    = 'net.minecraft.world.level.Level'
 'net.minecraft.world.server.ServerWorld'                       = 'net.minecraft.server.level.ServerLevel'
 'net.minecraft.world.storage.WorldSavedData'                    = 'net.minecraft.world.level.saveddata.SavedData'
 'net.minecraft.client.gui.screen.inventory.ContainerScreen'    = 'net.minecraft.client.gui.screens.inventory.AbstractContainerScreen'
 'net.minecraft.client.gui.screen.Screen'                       = 'net.minecraft.client.gui.screens.Screen'
 'net.minecraft.client.gui.AbstractGui'                         = 'net.minecraft.client.gui.GuiComponent'
 'net.minecraft.client.gui.FontRenderer'                        = 'net.minecraft.client.gui.Font'
 'net.minecraft.client.settings.KeyBinding'                      = 'net.minecraft.client.KeyMapping'
 'com.mojang.blaze3d.matrix.MatrixStack'                        = 'com.mojang.blaze3d.vertex.PoseStack'
 'net.minecraft.command.CommandSource'                          = 'net.minecraft.commands.CommandSourceStack'
 'net.minecraft.command.CommandException'                        = 'net.minecraft.commands.CommandRuntimeException'
 'net.minecraft.command.Commands'                                = 'net.minecraft.commands.Commands'
 'net.minecraftforge.fml.RegistryObject'                         = 'net.minecraftforge.registries.RegistryObject'
 'net.minecraftforge.fml.client.registry.ClientRegistry'         = 'net.minecraftforge.client.ClientRegistry'
 'net.minecraftforge.fml.network'                                = 'net.minecraftforge.network'
}

$simple = @(
  @('ContainerType',      'MenuType'),
  @('IInventory',         '@INV@'),
  @('Container',          'AbstractContainerMenu'),
  @('@INV@',              'Container'),
  @('PlayerInventory',    '@PINV@'),
  @('Inventory',          '@SIMPLE@'),
  @('@PINV@',             'Inventory'),
  @('@SIMPLE@',           'SimpleContainer'),
  @('ServerPlayerEntity', 'ServerPlayer'),
  @('PlayerEntity',       'Player'),
  @('CompoundNBT',        'CompoundTag'),
  @('ListNBT',            'ListTag'),
  @('ITextComponent',     'Component'),
  @('IFormattableTextComponent','MutableComponent'),
  @('TranslationTextComponent','TranslatableComponent'),
  @('StringTextComponent','TextComponent'),
  @('TextComponentTranslation','TranslatableComponent'),
  @('TextFormatting',     'ChatFormatting'),
  @('MatrixStack',        'PoseStack'),
  @('FontRenderer',       'Font'),
  @('AbstractGui',        'GuiComponent'),
  @('ContainerScreen',    'AbstractContainerScreen'),
  @('CommandSource',      'CommandSourceStack'),
  @('WorldSavedData',     'SavedData'),
  @('KeyBinding',         'KeyMapping'),
  @('ServerWorld',        'ServerLevel'),
  @('Vector3d',           'Vec3'),
  @('World',              'Level'),
  @('isRemote',           'isClientSide')
)
foreach ($f in $files) {
  $t = [System.IO.File]::ReadAllText($f.FullName)
  foreach ($k in $imports.Keys) { $t = $t.Replace($k, $imports[$k]) }
  foreach ($pair in $simple) { if ($pair[0].StartsWith("@")) { $t = $t.Replace($pair[0], $pair[1]) } else { $t = [regex]::Replace($t, "(?<![\w.])" + [regex]::Escape($pair[0]) + "\b", $pair[1]) } }
  [System.IO.File]::WriteAllText($f.FullName, $t, (New-Object System.Text.UTF8Encoding($false)))
}
"done: $($files.Count) files"
