package com.minx.minxforgeproject.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minx.minxforgeproject.model.BuildMode
import com.minx.minxforgeproject.model.StudioProject
import com.minx.minxforgeproject.ui.components.GlassCard
import com.minx.minxforgeproject.ui.components.LiquidSelectableChip
import com.minx.minxforgeproject.ui.components.StatusPill
import com.minx.minxforgeproject.ui.theme.LocalLiquidPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectsScreen(
    projects: List<StudioProject>,
    isPushingGitHub: Boolean,
    hasGitHubPat: Boolean,
    onPushGitHub: (StudioProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onCopyFeedback: (String) -> Unit
) {
    val palette = LocalLiquidPalette.current
    val clipboard = LocalClipboardManager.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf<BuildMode?>(null) }
    var expandedProjectId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(projects, searchQuery, selectedMode) {
        projects.filter { project ->
            val matchesMode = selectedMode == null || project.mode == selectedMode
            val matchesQuery = searchQuery.isBlank() ||
                project.name.contains(searchQuery, ignoreCase = true) ||
                project.targetLabel.contains(searchQuery, ignoreCase = true) ||
                project.summary.contains(searchQuery, ignoreCase = true)
            matchesMode && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Projects Vault",
                    color = palette.textPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${projects.size} saved workspace artifact(s)",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
            StatusPill(
                text = if (hasGitHubPat) "GITHUB READY" else "LOCAL ONLY",
                color = if (hasGitHubPat) palette.success else palette.textSecondary
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search projects, loaders, versions...") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = palette.accent
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = liquidTextFieldColors(palette)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidSelectableChip(
                label = "All",
                selected = selectedMode == null,
                onClick = { selectedMode = null }
            )
            BuildMode.entries.forEach { mode ->
                LiquidSelectableChip(
                    label = mode.label,
                    selected = selectedMode == mode,
                    onClick = { selectedMode = mode }
                )
            }
        }

        if (filtered.isEmpty()) {
            GlassCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "No matching projects found",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Generate a build from the Build tab to save it here.",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { project ->
                    val isExpanded = expandedProjectId == project.id
                    ProjectCard(
                        project = project,
                        isExpanded = isExpanded,
                        isPushing = isPushingGitHub,
                        onToggleExpand = {
                            expandedProjectId = if (isExpanded) null else project.id
                        },
                        onCopyAll = {
                            val bundle = project.files.joinToString("\n\n") {
                                "// === ${it.path} ===\n${it.content}"
                            }
                            clipboard.setText(AnnotatedString(bundle))
                            onCopyFeedback("Copied ${project.files.size} file(s) from ${project.name}")
                        },
                        onPushGitHub = { onPushGitHub(project) },
                        onDelete = { onDeleteProject(project.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectCard(
    project: StudioProject,
    isExpanded: Boolean,
    isPushing: Boolean,
    onToggleExpand: () -> Unit,
    onCopyAll: () -> Unit,
    onPushGitHub: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalLiquidPalette.current
    val dateLabel = remember(project.createdAt) {
        SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(project.createdAt))
    }

    GlassCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleExpand() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(text = project.mode.badge, color = palette.accent)
                    if (project.usedDemoMode) {
                        Spacer(modifier = Modifier.width(6.dp))
                        StatusPill(text = "SCAFFOLD", color = palette.warning)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = project.name,
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = project.targetLabel,
                    color = palette.accent.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = palette.accent
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = project.summary,
            color = palette.textSecondary,
            fontSize = 12.sp,
            maxLines = if (isExpanded) 10 else 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${project.files.size} files • ${project.modelUsed} • $dateLabel",
                color = palette.textSecondary,
                fontSize = 10.sp,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCopyAll, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy files",
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onPushGitHub,
                    enabled = !isPushing,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = "Push to GitHub",
                        tint = if (isPushing) palette.textSecondary else palette.success,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete project",
                        tint = palette.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                project.files.forEach { gf ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xAA040812))
                            .border(1.dp, palette.accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = gf.path,
                                color = palette.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = gf.content.take(1200),
                            color = palette.textPrimary.copy(alpha = 0.9f),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }
    }
}
