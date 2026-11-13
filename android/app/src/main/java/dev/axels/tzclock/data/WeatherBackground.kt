package dev.axels.tzclock.data

import android.graphics.*

/** Native still scenes corresponding to the React weather layers; no continuous widget animation. */
object WeatherBackground {

    fun bitmap(weather: Weather): Bitmap {
        val condition = FeatureRules.condition(weather.code, weather.day)
        val colors = when (condition) {
            "Sunny" -> intArrayOf(0xFF173A68.toInt(), 0xFF2477AC.toInt())
            "Clear night" -> intArrayOf(0xFF090D20.toInt(), 0xFF27304F.toInt())
            "Rain", "Thunderstorm" -> intArrayOf(0xFF111A32.toInt(), 0xFF354866.toInt())
            "Snow" -> intArrayOf(0xFF31485B.toInt(), 0xFF536E7C.toInt())
            else -> intArrayOf(0xFF253748.toInt(), 0xFF4E6474.toInt())
        }
        val result = Bitmap.createBitmap(640, 320, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val path = Path().apply { addRoundRect(RectF(0f,0f,640f,320f), 40f,40f,Path.Direction.CW) }
        canvas.clipPath(path)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f,0f,640f,320f,colors,null,Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f,0f,640f,320f,paint); paint.shader = null
        when (condition) {
            "Sunny" -> {
                paint.color = 0x55FFD477; canvas.drawCircle(550f,50f,95f,paint)
                paint.color = 0x99FFE5A0.toInt(); canvas.drawCircle(550f,50f,50f,paint)
            }
            "Clear night" -> {
                paint.color = 0x99FFFFFF.toInt()
                for (i in 0..35) canvas.drawCircle(((i*137)%640).toFloat(), ((i*73)%240).toFloat(), if (i%4==0) 2f else 1f, paint)
                canvas.drawCircle(550f,55f,30f,paint)
            }
            "Rain", "Thunderstorm" -> {
                paint.color = 0x448FC4F0; paint.strokeWidth = 2f
                for (i in 0..38) {
                    val x = ((i*79)%680).toFloat(); val y = ((i*47)%320).toFloat()
                    canvas.drawLine(x,y,x-10,y+23,paint)
                }
                if (condition == "Thunderstorm") {
                    paint.color = 0x88FFE6AF.toInt()
                    val bolt = Path().apply { moveTo(570f,20f); lineTo(543f,75f); lineTo(566f,71f); lineTo(540f,126f); lineTo(590f,58f); lineTo(566f,61f); close() }
                    canvas.drawPath(bolt,paint)
                }
            }
            "Snow" -> {
                paint.color = 0x77FFFFFF
                for (i in 0..45) canvas.drawCircle(((i*97)%640).toFloat(),((i*43)%320).toFloat(),(i%3+1).toFloat(),paint)
            }
            else -> {
                paint.color = 0x336E879E
                for (i in 0..3) canvas.drawOval(RectF(i*180f-70,35f+i*8, i*180f+150,100f+i*8),paint)
                if (condition == "Fog") {
                    paint.strokeWidth=12f; paint.color=0x228FA5B8
                    for (i in 0..4) canvas.drawLine(0f, i*60f+30f,640f,i*60f+30f,paint)
                }
            }
        }
        return result
    }
}
