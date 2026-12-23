package de.ktdevelopment.musetobeat

import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.io.File

internal fun msczFileFromTransferable(transferable: Transferable): File? {
    val file = singleFileFromTransferable(transferable) ?: return null
    return file.takeIf { it.isFile && it.extension.equals("mscz", ignoreCase = true) }
}

internal fun directoryFromTransferable(transferable: Transferable): File? {
    val file = singleFileFromTransferable(transferable) ?: return null
    return file.takeIf { it.isDirectory }
}

private fun singleFileFromTransferable(transferable: Transferable): File? {
    return try {
        if (!transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
            return null
        }

        val files = transferable.getTransferData(DataFlavor.javaFileListFlavor) as? List<*> ?: return null
        if (files.size != 1) return null

        val file = files.single() as? File ?: return null
        file.takeIf { it.exists() }
    } catch (_: Exception) {
        null
    }
}