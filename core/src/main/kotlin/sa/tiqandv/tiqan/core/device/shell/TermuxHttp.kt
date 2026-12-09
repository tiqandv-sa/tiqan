package sa.tiqandv.tiqan.core.device.shell

import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

object TermuxHttp {
    fun executeCommand(command: String): Pair<Int, String> {
        return try {
            val url = URL("http://127.0.0.1:8000/exec")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("x-Api-key", "sa.tiqandv.tiqan")
            connection.setRequestProperty("Content-Type", "text/plain")
            connection.doOutput = true
            
            connection.outputStream.use { it.write(command.toByteArray(Charsets.UTF_8)) }
            
            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val output = stream?.bufferedReader()?.readText() ?: ""
            
            Pair(if (responseCode == 200) 0 else 1, output)
        } catch (e: Exception) {
            Pair(-1, e.message ?: "Unknown error")
        }
    }
}
