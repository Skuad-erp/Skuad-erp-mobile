package com.webapp.skuad.ui.scan

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.viewfinder.core.ImplementationMode
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.webapp.skuad.R
import com.webapp.skuad.ui.component.SkuadButton
import com.webapp.skuad.ui.theme.Radius
import com.webapp.skuad.ui.theme.SkuadTheme
import com.webapp.skuad.ui.theme.SkuadTypography
import com.webapp.skuad.ui.theme.Spacing
import kotlinx.coroutines.awaitCancellation
import androidx.camera.core.Preview as CameraUseCasePreview

// 스캔 화면 공용 카메라: 권한 요청, 프리뷰, 손전등, 바코드 안내 네모
@Composable
fun ScanCameraView(compact: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    // 프리뷰에서는 권한을 확인할 수 없어 허용된 모습으로 그림
    val inPreview = LocalInspectionMode.current
    fun isGranted() = inPreview ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    var hasPermission by remember { mutableStateOf(isGranted()) }
    var torchOn by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasPermission = granted }

    // 화면에 들어왔을 때 한 번
    LaunchedEffect(Unit) {
        if (!hasPermission) launcher.launch(Manifest.permission.CAMERA)
    }
    // 설정에서 허용하고 돌아온 경우 다시 확인
    LifecycleResumeEffect(Unit) {
        hasPermission = isGranted()
        onPauseOrDispose { }
    }

    val area = modifier
        .fillMaxWidth()
        .padding(start = Spacing.md, end = Spacing.md, top = Spacing.xxs)
        .height(if (compact) 300.dp else 400.dp)

    if (!hasPermission) {
        Column(
            modifier = area,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterVertically),
        ) {
            Text(text = stringResource(R.string.scan_permission_denied_info))
            SkuadButton(
                text = stringResource(R.string.scan_permission_open_settings),
                onClick = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                },
            )
        }
        return
    }

    Box(
        modifier = area
            .clip(Radius.shape)
            .background(SkuadTheme.colors.text),
    ) {
        ScanCameraPreview(torchOn = torchOn, modifier = Modifier.fillMaxSize())

        // 손전등
        OutlinedButton(
            onClick = { torchOn = !torchOn },
            shape = Radius.shape,
            border = BorderStroke(1.dp, SkuadTheme.colors.textHint),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = SkuadTheme.colors.text,
                contentColor = SkuadTheme.colors.onPrimary,
            ),
            contentPadding = PaddingValues(horizontal = Spacing.sm),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(Spacing.sm)
                .height(48.dp),
        ) {
            Icon(
                painter = painterResource(if (torchOn) R.drawable.ic_torch_on else R.drawable.ic_torch),
                contentDescription = null,
                modifier = Modifier.size(width = 20.dp, height = 24.dp),
            )
//            Spacer(Modifier.width(Spacing.xxs))
//            Text(stringResource(R.string.scan_torch))
        }

        // 가이드
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            // 네모와 문구 간격
            verticalArrangement = Arrangement.spacedBy(if (compact) Spacing.sm else Spacing.lg),
        ) {
            Box(
                Modifier
                    .size(width = 260.dp, height = if (compact) 90.dp else 120.dp)
                    .border(2.dp, SkuadTheme.colors.onPrimary, Radius.shape),
            )
            Text(
                text = stringResource(R.string.scan_arrival_hint),
                color = SkuadTheme.colors.onPrimary,
                style = SkuadTypography.Body,
            )
        }
    }
}

@Composable
private fun ScanCameraPreview(torchOn: Boolean, modifier: Modifier = Modifier) {

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(lifecycleOwner) {
        val cameraProvider = ProcessCameraProvider.awaitInstance(context)
        val preview = CameraUseCasePreview.Builder().build().apply {
            setSurfaceProvider { surfaceRequest = it }
        }

        try {
            //화면에 있는 동안 유지
            camera = cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview
            )
            awaitCancellation()
        } finally {
            // 화면을 나가면 카메라 언바인드
            cameraProvider.unbind(preview)
        }
    }

    LaunchedEffect(camera, torchOn) {
        camera?.cameraControl?.enableTorch(torchOn)
    }

    surfaceRequest?.let {
        CameraXViewfinder(
            surfaceRequest = it,
            implementationMode = ImplementationMode.EMBEDDED,
            modifier = modifier
        )
    }
}

// 카메라 영상은 프리뷰에 안 나오고 손전등 · 안내 네모만 보임
@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ScanCameraViewPreview() {
    SkuadTheme {
        Column {
            ScanCameraView(compact = false)
            ScanCameraView(compact = true)
        }
    }
}
