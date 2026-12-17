package com.novavault.wallet.feature.assets.ui.receive

import com.novavault.wallet.feature.assets.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.novavault.wallet.core.ui.R as UiR
import com.novavault.wallet.core.ui.components.BannerSeverity
import com.novavault.wallet.core.ui.components.CopyIconButton
import com.novavault.wallet.core.ui.components.NovaCard
import com.novavault.wallet.core.ui.components.StatusPill
import com.novavault.wallet.core.ui.components.WarningBanner
import com.novavault.wallet.core.common.util.Format

/** Renders a QR code from a ZXing BitMatrix with plain Canvas - no bitmap juggling. */
@Composable
fun QrCodeView(content: String, modifier: Modifier = Modifier) {
    val matrix = remember(content) {
        val hints = mapOf(EncodeHintType.MARGIN to 2, EncodeHintType.CHARACTER_SET to "UTF-8")
        QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 600, 600, hints)
    }
    val fg = Color.White
    val bg = Color.Transparent
    Canvas(modifier = modifier) {
        val n = matrix.width
        val cell = size.width / n
        drawRect(color = bg)
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix.get(x, y)) {
                    drawRect(
                        color = fg,
                        topLeft = Offset(cell * x, cell * y),
                        size = androidx.compose.ui.geometry.Size(cell, cell),
                        style = Fill,
                    )
                }
            }
        }
    }
}

@Composable
fun ReceiveScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReceiveViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.receive_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusPill(label = state.networkLabel, isReachable = true)
            Spacer(Modifier.padding(4.dp))
            Text(stringResource(R.string.receive_network_note), style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(20.dp))
        val address = state.address
        NovaCard(contentPadding = 20.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (address != null) {
                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0A0F1E))
                            .padding(10.dp),
                    ) {
                        QrCodeView(content = address, modifier = Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(address, style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    CopyIconButton(text = address, contentDescription = stringResource(R.string.receive_copy))
                } else {
                    Text(stringResource(R.string.receive_no_wallet), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        WarningBanner(
            severity = BannerSeverity.WARNING,
            title = stringResource(R.string.receive_warning_title),
            message = stringResource(R.string.receive_warning_body),
        )
        Spacer(Modifier.height(24.dp))
    }
}
