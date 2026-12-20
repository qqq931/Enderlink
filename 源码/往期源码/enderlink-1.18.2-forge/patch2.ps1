$dst = 'C:\Users\36948\Doubao\chats\2026-12-19\new-chat\enderlink-1.18.2-forge\src\main\java'
$files = Get-ChildItem $dst -Recurse -Filter '*.java'

$imports = [ordered]@{
 'net.minecraft.util.math.MathHelper'                             = 'net.minecraft.util.Mth'
 'net.minecraft.sound.SoundEvents'                                = 'net.minecraft.sounds.SoundEvents'
 'net.minecraft.world.storage.DimensionSavedDataManager'          = 'net.minecraft.world.level.storage.DimensionDataStorage'
 'net.minecraft.nbt.CompressedStreamTools'                        = 'net.minecraft.nbt.NbtIo'
 'net.minecraft.network.PacketBuffer'                             = 'net.minecraft.network.FriendlyByteBuf'
 'net.minecraftforge.common.extensions.IForgeContainerType'       = 'net.minecraftforge.common.extensions.IForgeMenuType'
 'import net.minecraftforge.common.util.Constants;'               = 'import net.minecraft.nbt.Tag;'
}

$simple = @(
  @('MathHelper',                'Mth'),
  @('DimensionSavedDataManager', 'DimensionDataStorage'),
  @('CompressedStreamTools',     'NbtIo'),
  @('PacketBuffer',              'FriendlyByteBuf'),
  @('IForgeContainerType',       'IForgeMenuType'),
  @('Constants.NBT.TAG_COMPOUND', 'Tag.TAG_COMPOUND'),
  @('Constants.NBT.TAG_LIST',     'Tag.TAG_LIST'),
  @('Constants.NBT.TAG_STRING',   'Tag.TAG_STRING')
)

foreach ($f in $files) {
  $t = [System.IO.File]::ReadAllText($f.FullName)
  foreach ($k in $imports.Keys) { $t = $t.Replace($k, $imports[$k]) }
  foreach ($pair in $simple) {
    $t = [regex]::Replace($t, "(?<![\w.])" + [regex]::Escape($pair[0]) + "\b", $pair[1])
  }
  [System.IO.File]::WriteAllText($f.FullName, $t, (New-Object System.Text.UTF8Encoding($false)))
}
"patched"
