package com.mizan.bulldm.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.mizan.bulldm.R
import com.mizan.bulldm.core.model.Category

@DrawableRes
fun Category.iconRes(): Int = when (this) {
    Category.VIDEO -> R.drawable.ic_video_file
    Category.AUDIO -> R.drawable.ic_audio_file
    Category.IMAGE -> R.drawable.ic_image_file
    Category.DOCUMENT -> R.drawable.ic_description
    Category.ARCHIVE -> R.drawable.ic_folder_zip
    Category.APK -> R.drawable.ic_android
    Category.TORRENT -> R.drawable.ic_torrent
    Category.OTHER -> R.drawable.ic_insert_drive_file
}

@Composable
fun categoryIconVector(category: Category): ImageVector {
    return ImageVector.vectorResource(category.iconRes())
}
