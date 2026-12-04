package com.example

import androidx.compose.ui.graphics.Color
import com.example.studio.data.StudioCatalog
import com.example.studio.model.AspectRatioPreset
import com.example.studio.model.EditorFontStyle
import com.example.studio.model.StickerKind
import com.example.studio.model.TextLayer
import com.example.studio.auth.extractInstagramHandle
import com.example.studio.auth.extractYouTubeHandle
import com.example.studio.cloud.CloudStudioProject
import com.example.studio.cloud.CreatorSocialConstants
import com.example.studio.cloud.StudioDocumentCodec
import com.example.studio.model.CanvasBackground
import com.example.studio.model.StickerLayer
import com.example.studio.video.VideoEditorViewModel
import com.example.studio.video.VideoFilterPreset
import com.example.studio.video.VideoOverlayPosition
import com.example.studio.viewmodel.EditorViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioEditorTest {

    @Test
    fun `aspect ratio and custom dimensions update document and support undo redo`() {
        val vm = EditorViewModel()
        assertEquals(1920, vm.uiState.value.document.canvasWidthPx)
        assertEquals(1080, vm.uiState.value.document.canvasHeightPx)

        vm.setAspectPreset(AspectRatioPreset.SQUARE_1_1)
        assertEquals(1080, vm.uiState.value.document.canvasWidthPx)
        assertEquals(1080, vm.uiState.value.document.canvasHeightPx)
        assertTrue(vm.uiState.value.canUndo)

        vm.setCustomDimensions(1280, 720)
        assertEquals(1280, vm.uiState.value.document.canvasWidthPx)
        assertEquals(720, vm.uiState.value.document.canvasHeightPx)

        vm.undo()
        assertEquals(1080, vm.uiState.value.document.canvasWidthPx)
        assertTrue(vm.uiState.value.canRedo)

        vm.redo()
        assertEquals(1280, vm.uiState.value.document.canvasWidthPx)
    }

    @Test
    fun `layer ordering duplicate and delete work cleanly`() {
        val vm = EditorViewModel()
        val initialCount = vm.uiState.value.document.layers.size
        vm.addStickerLayer(StickerKind.LIGHTNING)
        assertEquals(initialCount + 1, vm.uiState.value.document.layers.size)

        val addedId = vm.uiState.value.selectedLayerId!!
        vm.sendSelectedBackward()
        val idxAfterBack = vm.uiState.value.document.layers.indexOfFirst { it.id == addedId }
        assertEquals(initialCount - 1, idxAfterBack)

        vm.bringSelectedForward()
        val idxAfterFwd = vm.uiState.value.document.layers.indexOfFirst { it.id == addedId }
        assertEquals(initialCount, idxAfterFwd)

        vm.duplicateSelectedLayer()
        assertEquals(initialCount + 2, vm.uiState.value.document.layers.size)

        vm.deleteSelectedLayer()
        assertEquals(initialCount + 1, vm.uiState.value.document.layers.size)
    }

    @Test
    fun `starter templates and text styling update layers cleanly`() {
        val vm = EditorViewModel()
        StudioCatalog.starterTemplates.forEach { tpl ->
            vm.applyTemplate(tpl)
            assertEquals(tpl.aspectPreset, vm.uiState.value.document.aspectPreset)
            assertTrue(vm.uiState.value.document.layers.isNotEmpty())
        }

        vm.addTextLayer("STUDIO TEST")
        vm.updateSelectedTextLayer(true) {
            it.copy(
                fontStyle = EditorFontStyle.BEBAS_NEUE,
                boxEnabled = true,
                strokeEnabled = true,
                shadowEnabled = true
            )
        }
        val selected = vm.uiState.value.selectedLayer as? TextLayer
        assertNotNull(selected)
        assertEquals(EditorFontStyle.BEBAS_NEUE, selected!!.fontStyle)
        assertTrue(selected.boxEnabled)
        assertTrue(selected.strokeEnabled)
        assertTrue(selected.shadowEnabled)
    }

    @Test
    fun `video editor viewmodel filters rotation mute and overlay update state`() {
        val videoVm = VideoEditorViewModel()
        videoVm.selectFilter(VideoFilterPreset.CINEMA)
        videoVm.rotate90()
        videoVm.toggleMuteAudio()
        videoVm.updateOverlayText("MY REEL")
        videoVm.updateOverlayPosition(VideoOverlayPosition.TOP)
        videoVm.updateOverlayColor(Color.Cyan)

        val state = videoVm.uiState.value
        assertEquals(VideoFilterPreset.CINEMA, state.filterPreset)
        assertEquals(90f, state.rotationDegrees)
        assertTrue(state.muteAudio)
        assertEquals("MY REEL", state.overlayText)
        assertEquals(VideoOverlayPosition.TOP, state.overlayPosition)
        assertEquals(Color.Cyan, state.overlayColor)
    }

    @Test
    fun `cloud document codec round-trips backgrounds and layers cleanly`() {
        val tpl = StudioCatalog.starterTemplates.first()
        val vm = EditorViewModel()
        vm.applyTemplate(tpl)
        val doc = vm.uiState.value.document

        val encodedBg = StudioDocumentCodec.encodeBackground(doc.background)
        val encodedLayers = StudioDocumentCodec.encodeLayers(doc.layers)

        val cloudProj = CloudStudioProject(
            id = "proj_1",
            userId = "user_1",
            title = "Roundtrip",
            aspectPreset = doc.aspectPreset.name,
            canvasWidthPx = doc.canvasWidthPx.toLong(),
            canvasHeightPx = doc.canvasHeightPx.toLong(),
            background = encodedBg,
            overlayDimAlpha = doc.overlayDimAlpha.toDouble(),
            layers = encodedLayers,
            headlinePreview = "FINAL CLUTCH",
            layerCount = encodedLayers.size.toLong()
        )

        val decoded = StudioDocumentCodec.decodeProjectToDocument(cloudProj)
        assertEquals(doc.canvasWidthPx, decoded.canvasWidthPx)
        assertEquals(doc.canvasHeightPx, decoded.canvasHeightPx)
        assertEquals(doc.aspectPreset, decoded.aspectPreset)
        assertTrue(decoded.background is CanvasBackground.DrawableAsset)
        assertEquals(doc.layers.size, decoded.layers.size)
        assertTrue(decoded.layers.any { it is TextLayer && it.text == "FINAL CLUTCH" })
        assertTrue(decoded.layers.any { it is StickerLayer && it.kind == StickerKind.LIVE_PILL })
    }

    @Test
    fun `creator social handle extractors parse instagram and youtube URLs`() {
        assertEquals(
            "@akeel___12_11",
            extractInstagramHandle(CreatorSocialConstants.DEFAULT_INSTAGRAM_URL)
        )
        assertEquals(
            "@hassan00091",
            extractYouTubeHandle(CreatorSocialConstants.DEFAULT_YOUTUBE_URL)
        )
    }
}
