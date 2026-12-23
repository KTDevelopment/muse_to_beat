package de.ktdevelopment.musetobeat

import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MusescoreFileDropTest {

    @Test
    fun `accepts a single existing mscz file`() {
        val file = msczFixture()

        assertEquals(file, msczFileFromTransferable(FileListTransferable(listOf(file))))
    }

    @Test
    fun `accepts mscz extension case insensitively`() {
        withTemporaryFile(".MSCZ") { file ->
            assertEquals(file, msczFileFromTransferable(FileListTransferable(listOf(file))))
        }
    }

    @Test
    fun `rejects a file with another extension`() {
        withTemporaryFile(".mscx") { file ->
            assertNull(msczFileFromTransferable(FileListTransferable(listOf(file))))
        }
    }

    @Test
    fun `rejects a directory`() {
        val directory = Files.createTempDirectory("musetobeat-drop").toFile()
        try {
            assertNull(msczFileFromTransferable(FileListTransferable(listOf(directory))))
        } finally {
            Files.deleteIfExists(directory.toPath())
        }
    }

    @Test
    fun `rejects multiple files`() {
        withTemporaryFile(".mscx") { otherFile ->
            assertNull(
                msczFileFromTransferable(FileListTransferable(listOf(msczFixture(), otherFile)))
            )
        }
    }

    @Test
    fun `rejects a transfer without file list flavor`() {
        assertNull(msczFileFromTransferable(StringTransferable()))
    }

    @Test
    fun `rejects invalid file list data`() {
        assertNull(msczFileFromTransferable(FileListTransferable(listOf("not a file"))))
    }

    @Test
    fun `accepts a single existing directory`() {
        withTemporaryDirectory { directory ->
            assertEquals(directory, directoryFromTransferable(FileListTransferable(listOf(directory))))
        }
    }

    @Test
    fun `rejects a file when a directory is expected`() {
        assertNull(directoryFromTransferable(FileListTransferable(listOf(msczFixture()))))
    }

    @Test
    fun `rejects multiple directories`() {
        withTemporaryDirectory { firstDirectory ->
            withTemporaryDirectory { secondDirectory ->
                assertNull(
                    directoryFromTransferable(
                        FileListTransferable(listOf(firstDirectory, secondDirectory))
                    )
                )
            }
        }
    }

    @Test
    fun `rejects a missing directory`() {
        val parent = Files.createTempDirectory("musetobeat-drop").toFile()
        val missingDirectory = File(parent, "missing")
        try {
            assertNull(directoryFromTransferable(FileListTransferable(listOf(missingDirectory))))
        } finally {
            Files.deleteIfExists(parent.toPath())
        }
    }

    @Test
    fun `rejects a transfer without file list flavor for directories`() {
        assertNull(directoryFromTransferable(StringTransferable()))
    }

    private fun msczFixture(): File =
        File(requireNotNull(javaClass.getResource("/muse_inputs/Konflikt.mscz")).toURI())

    private fun withTemporaryFile(suffix: String, block: (File) -> Unit) {
        val path = Files.createTempFile("musetobeat-drop", suffix)
        try {
            block(path.toFile())
        } finally {
            Files.deleteIfExists(path)
        }
    }

    private fun withTemporaryDirectory(block: (File) -> Unit) {
        val path = Files.createTempDirectory("musetobeat-drop")
        try {
            block(path.toFile())
        } finally {
            Files.deleteIfExists(path)
        }
    }

    private class FileListTransferable(private val data: Any) : Transferable {
        override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.javaFileListFlavor)

        override fun isDataFlavorSupported(flavor: DataFlavor): Boolean =
            flavor == DataFlavor.javaFileListFlavor

        override fun getTransferData(flavor: DataFlavor): Any {
            if (!isDataFlavorSupported(flavor)) throw UnsupportedFlavorException(flavor)
            return data
        }
    }

    private class StringTransferable : Transferable {
        override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.stringFlavor)

        override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor == DataFlavor.stringFlavor

        override fun getTransferData(flavor: DataFlavor): Any {
            if (!isDataFlavorSupported(flavor)) throw UnsupportedFlavorException(flavor)
            return "not a file list"
        }
    }
}