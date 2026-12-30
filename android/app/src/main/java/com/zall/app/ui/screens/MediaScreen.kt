package com.zall.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zall.app.ui.components.SectionCard
import com.zall.app.viewmodel.AppViewModel

/**
 * Media management: avatar/cover uploads, gallery grid, and document uploads
 * (PDF/Office/text) with open/copy/delete actions. Files live in Supabase
 * Storage; rows in user_files control what the public page may list (RLS).
 */
@Composable
fun MediaScreen(vm: AppViewModel) {
    val profile by vm.profile.collectAsState()
    val gallery by vm.gallery.collectAsState()
    val files by vm.files.collectAsState()
    val context = LocalContext.current

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { vm.uploadAvatarOrCover(it, isCover = false) }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { vm.uploadAvatarOrCover(it, isCover = true) }
    }
    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { vm.addGalleryImage(it) }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { vm.addFile(it) }
    }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard("الصورة الشخصية والغلاف", icon = Icons.Filled.AccountCircle) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { avatarPicker.launch("image/*") }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("رفع صورة شخصية")
                }
                OutlinedButton(onClick = { coverPicker.launch("image/*") }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("رفع غلاف")
                }
            }
            profile?.avatarUrl?.let { url ->
                Spacer(Modifier.height(10.dp))
                AsyncImage(
                    model = url,
                    contentDescription = "الصورة الشخصية الحالية",
                    modifier = Modifier.size(96.dp),
                    contentScale = ContentScale.Crop,
                )
            }
        }

        SectionCard("معرض الصور", icon = Icons.Filled.PhotoLibrary) {
            Text(
                if (profile?.showGallery == false) "المعرض مخفي حالياً بمفتاح الخصوصية — لن يراه أحد من الصفحة العامة." else "تظهر الصور في بروفايلك العام ما لم تُخفِ المعرض من المحرر.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Button(onClick = { galleryPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("إضافة صورة للمعرض")
            }
            if (gallery.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                // Fixed-height grid inside a scrollable column.
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(gallery) { item ->
                        Column {
                            AsyncImage(
                                model = item.imageUrl,
                                contentDescription = "صورة من المعرض",
                                modifier = Modifier
                                    .size(100.dp)
                                    .clickable {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.imageUrl)))
                                    },
                                contentScale = ContentScale.Crop,
                            )
                            item.id?.let { id ->
                                TextButton(onClick = { vm.deleteGalleryItem(id) }) { Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("حذف") }
                            }
                        }
                    }
                }
            }
        }

        SectionCard("الملفات (PDF / مستندات)", icon = Icons.Filled.Folder) {
            Text(
                "تُرفع على التخزين السحابي وتظهر بروابط فتح/تحميل في بروفايلك العام ما لم تُخفِ الملفات من المحرر.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Button(onClick = { filePicker.launch("*/*") }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("رفع ملف جديد")
            }
            Spacer(Modifier.height(8.dp))
            if (files.isEmpty()) {
                Text("لا ملفات مرفوعة بعد.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            files.forEach { file ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(file.fileName, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${file.fileType ?: ""} · ${formatSize(file.sizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(file.fileUrl)))
                    }) { Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("فتح") }
                    file.id?.let { id ->
                        TextButton(onClick = { vm.deleteFile(id) }) { Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("حذف") }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

private fun formatSize(bytes: Long?): String {
    if (bytes == null) return ""
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format("%.1f KB", bytes / 1024.0)
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
