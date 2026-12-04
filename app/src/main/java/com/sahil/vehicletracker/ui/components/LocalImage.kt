package com.sahil.vehicletracker.ui.components

import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricCar
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sahil.vehicletracker.R
import com.sahil.vehicletracker.VehicleTrackerApp
import com.sahil.vehicletracker.domain.model.VehicleCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun VehicleCategory.icon(): ImageVector = when (this) {
    VehicleCategory.TWO_WHEELER -> Icons.Rounded.TwoWheeler
    VehicleCategory.CAR -> Icons.Rounded.DirectionsCar
    VehicleCategory.OTHER_FOUR_WHEELER -> Icons.Rounded.LocalShipping
    VehicleCategory.ELECTRIC_VEHICLE -> Icons.Rounded.ElectricCar
}

@DrawableRes
fun VehicleCategory.illustrationRes(): Int = when (this) {
    VehicleCategory.TWO_WHEELER -> R.drawable.ic_vehicle_two_wheeler
    VehicleCategory.CAR -> R.drawable.ic_vehicle_car
    VehicleCategory.OTHER_FOUR_WHEELER -> R.drawable.ic_vehicle_other_four_wheeler
    VehicleCategory.ELECTRIC_VEHICLE -> R.drawable.ic_vehicle_ev
}

@Composable
private fun rememberDecodedVehicleBitmap(
    photoPath: String?,
    maxDimension: Int
): ImageBitmap? {
    val context = LocalContext.current
    val attachmentManager = (context.applicationContext as VehicleTrackerApp).container.attachmentManager

    val bitmapState = produceState<ImageBitmap?>(initialValue = null, key1 = photoPath, key2 = maxDimension) {
        value = withContext(Dispatchers.IO) {
            val file = attachmentManager.resolveFile(photoPath) ?: return@withContext null
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                var sampleSize = 1
                while (maxDim / sampleSize > maxDimension) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }
    return bitmapState.value
}

@Composable
fun VehicleAvatar(
    photoPath: String?,
    category: VehicleCategory,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium
) {
    val loadedBitmap = rememberDecodedVehicleBitmap(photoPath = photoPath, maxDimension = 512)
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (loadedBitmap != null) {
            Image(
                bitmap = loadedBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = category.illustrationRes()),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            )
        }
    }
}

@Composable
fun VehicleHeroImage(
    photoPath: String?,
    category: VehicleCategory,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium
) {
    val loadedBitmap = rememberDecodedVehicleBitmap(photoPath = photoPath, maxDimension = 1024)
    if (loadedBitmap != null) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Image(
                bitmap = loadedBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.35f)
                            )
                        )
                    )
            )
        }
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = category.illustrationRes()),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 14.dp)
            )
        }
    }
}
