package com.sabbirtop111.sabbircloud.presentation.gallery.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.common.DayBucket
import com.sabbirtop111.sabbircloud.presentation.common.Formatters
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.date_days_ago
import com.sabbirtop111.sabbircloud.resources.date_today
import com.sabbirtop111.sabbircloud.resources.date_yesterday
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DayHeaderRow(dayStartMillis: Long, modifier: Modifier = Modifier) {
    Text(
        text = when (val bucket = Formatters.dayBucket(dayStartMillis)) {
            DayBucket.Today -> stringResource(Res.string.date_today)
            DayBucket.Yesterday -> stringResource(Res.string.date_yesterday)
            is DayBucket.DaysAgo -> stringResource(Res.string.date_days_ago, bucket.days)
            is DayBucket.Absolute -> bucket.text
        },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .semantics { heading() }
            .padding(start = 4.dp, top = 12.dp, bottom = 4.dp)
    )
}
