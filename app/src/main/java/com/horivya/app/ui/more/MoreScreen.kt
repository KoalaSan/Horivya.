package com.horivya.app.ui.more

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.horivya.app.R
import com.horivya.app.ui.navigation.AppNavigator

private data class MoreEntry(val title: Int, val summary: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector, val open: (AppNavigator) -> Unit)

@Composable
fun MoreScreen(nav: AppNavigator) {
    val entries = listOf(
        MoreEntry(R.string.nav_shopping, R.string.more_shopping_summary, Icons.Outlined.ShoppingCart, AppNavigator::openShopping),
        MoreEntry(R.string.nav_routines, R.string.more_routines_summary, Icons.Outlined.Spa, AppNavigator::openRoutines),
        MoreEntry(R.string.more_availability, R.string.more_availability_summary, Icons.Outlined.Schedule, AppNavigator::openAvailability),
        MoreEntry(R.string.more_planning, R.string.more_planning_summary, Icons.Outlined.Tune, AppNavigator::openPlanning),
        MoreEntry(R.string.more_insights, R.string.more_insights_summary, Icons.Outlined.Insights, AppNavigator::openInsights),
        MoreEntry(R.string.more_templates, R.string.more_templates_summary, Icons.Outlined.FormatListBulleted, AppNavigator::openTemplates),
        MoreEntry(R.string.more_calendar_sync, R.string.more_calendar_sync_summary, Icons.Outlined.SettingsBackupRestore, AppNavigator::openBackup),
        MoreEntry(R.string.nav_settings, R.string.more_settings_summary, Icons.Outlined.Settings, AppNavigator::openSettings),
        MoreEntry(R.string.more_about, R.string.more_about_summary, Icons.Outlined.Info, AppNavigator::openAbout),
    )
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_more)) }) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { Card(Modifier.fillMaxWidth().padding(bottom = 8.dp)) { Column(Modifier.padding(20.dp)) { Text(stringResource(R.string.more_title), style = MaterialTheme.typography.headlineSmall); Text(stringResource(R.string.more_text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) } } }
            items(entries) { entry ->
                Card(Modifier.fillMaxWidth().clickable { entry.open(nav) }) {
                    ListItem(
                        leadingContent = { Icon(entry.icon, contentDescription = null) },
                        headlineContent = { Text(stringResource(entry.title)) },
                        supportingContent = { Text(stringResource(entry.summary)) },
                    )
                }
            }
        }
    }
}
