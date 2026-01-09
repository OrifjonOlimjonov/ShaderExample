package uz.orifjon.shaderexample

import android.graphics.RuntimeShader
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.intellij.lang.annotations.Language
import uz.orifjon.shaderexample.ui.theme.ShaderExampleTheme
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShaderExampleTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    WaterFillAnimationWithJustCanvas()
//                    WaterFillAnimationWithShader()
                }
            }
        }
    }
}

@Composable
fun WaterFillAnimationWithJustCanvas() {
    var isAnimating by remember { mutableStateOf(true) }

    val waterLevel by animateFloatAsState(
        targetValue = if (isAnimating) 0.0f else 1f,
        animationSpec = tween(durationMillis = 3000, easing = LinearEasing),
        label = "water_level"
    )

    val waveOffset by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_offset"
    )

    val steps = 100
    val waveFrequency = 3f
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(250.dp, 400.dp)
        ) {
            val glassWidth = size.width * 0.7f
            val glassHeight = size.height * 0.85f
            val glassTop = size.height * 0.1f
            val glassLeft = (size.width - glassWidth) / 2f

            val glassPath = Path().apply {
                moveTo(glassLeft + glassWidth * 0.15f, glassTop)
                lineTo(glassLeft + glassWidth * 0.85f, glassTop)
                lineTo(glassLeft + glassWidth, glassTop + glassHeight)
                lineTo(glassLeft, glassTop + glassHeight)
                close()
            }

            val waterHeight = glassHeight * waterLevel
            val waterTop = glassTop + glassHeight - waterHeight

            val waterPath = Path().apply {
                val waveAmplitude = 8f

                moveTo(glassLeft, glassTop + glassHeight)
                lineTo(glassLeft, waterTop)

                for (i in 0..steps) {
                    val x = glassLeft + (glassWidth * i / steps)
                    val angle = (waveOffset + (i * 360f / steps) * waveFrequency) * Math.PI / 180f
                    val y = waterTop + (sin(angle) * waveAmplitude).toFloat()
                    lineTo(x, y)
                }

                lineTo(glassLeft + glassWidth, glassTop + glassHeight)
                close()
            }

            val waterBrush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF4FC3F7),
                    Color(0xFF0288D1),
                    Color(0xFF01579B)
                ),
                startY = waterTop,
                endY = glassTop + glassHeight
            )

            clipPath(glassPath) {
                drawPath(
                    path = waterPath,
                    brush = waterBrush
                )
                drawPath(
                    path = Path().apply {
                        val highlightTop = waterTop - 5f
                        moveTo(glassLeft, highlightTop)

                        for (i in 0..steps) {
                            val x = glassLeft + (glassWidth * i / steps)
                            val angle = (waveOffset + (i * 360f / steps) * waveFrequency) * Math.PI / 180f
                            val y = highlightTop + (sin(angle) * 8f).toFloat()
                            lineTo(x, y)
                        }

                        lineTo(glassLeft + glassWidth, highlightTop - 20f)
                        lineTo(glassLeft, highlightTop - 20f)
                        close()
                    },
                    color = Color.White.copy(alpha = 0.3f)
                )
            }

            drawPath(
                path = glassPath,
                color = Color(0xFFB0BEC5),
                style = Stroke(width = 4f)
            )

            drawPath(
                path = Path().apply {
                    moveTo(glassLeft + glassWidth * 0.2f, glassTop + 20f)
                    lineTo(glassLeft + glassWidth * 0.25f, glassTop + 80f)
                },
                color = Color.White.copy(alpha = 0.4f),
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = { isAnimating = !isAnimating },
            modifier = Modifier
                .width(200.dp)
                .height(56.dp)
        ) {
            Text(
                text = if (isAnimating) "Boshlash" else "To'xtatish",
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 18.sp
                )
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "${((waterLevel) * 100).toInt()}% to'ldi",
            style = androidx.compose.ui.text.TextStyle(
                fontSize = 24.sp,
                color = Color(0xFF0288D1),
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
        )
    }
}

@Language("AGSL")
val WATER_SHADER = """
    uniform float2 resolution;
    uniform float time;
    uniform float waterLevel;
     
    float hash(float2 p) {
        return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453);
    }
    
    float noise(float2 p) {
        float2 i = floor(p);
        float2 f = fract(p);
        f = f * f * (3.0 - 2.0 * f);
        
        float a = hash(i);
        float b = hash(i + float2(1.0, 0.0));
        float c = hash(i + float2(0.0, 1.0));
        float d = hash(i + float2(1.0, 1.0));
        
        return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
    }
     
    float waves(float2 pos, float time) {
        float wave1 = sin(pos.x * 3.0 + time * 2.0) * 0.02;
        float wave2 = sin(pos.x * 5.0 - time * 1.5) * 0.015;
        float wave3 = sin(pos.x * 7.0 + time * 3.0) * 0.01;
        return wave1 + wave2 + wave3;
    }
    
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / resolution;
         
        float waterY = 1.0 - waterLevel;
        float waveEffect = waves(uv, time);
        float surface = waterY + waveEffect;
         
        float glassTop = 0.1;
        float glassBottom = 0.95;
        float glassLeftTop = 0.25;
        float glassRightTop = 0.75;
        float glassLeftBottom = 0.15;
        float glassRightBottom = 0.85;
        
        float topWidth = glassRightTop - glassLeftTop;
        float bottomWidth = glassRightBottom - glassLeftBottom;
        float t = (uv.y - glassTop) / (glassBottom - glassTop);
        float leftEdge = mix(glassLeftTop, glassLeftBottom, t);
        float rightEdge = mix(glassRightTop, glassRightBottom, t);
        
        bool insideGlass = uv.y > glassTop && uv.y < glassBottom && 
                          uv.x > leftEdge && uv.x < rightEdge;
        
        if (!insideGlass) {
            return half4(0.96, 0.96, 0.96, 1.0);  
        }
         
        if (uv.y > surface) { 
            float depth = (uv.y - surface) / (glassBottom - surface);
             
            float3 waterColorTop = float3(0.31, 0.76, 0.97);    
            float3 waterColorMid = float3(0.01, 0.53, 0.82);   
            float3 waterColorBot = float3(0.0, 0.34, 0.61);     
            
            float3 waterColor;
            if (depth < 0.5) {
                waterColor = mix(waterColorTop, waterColorMid, depth * 2.0);
            } else {
                waterColor = mix(waterColorMid, waterColorBot, (depth - 0.5) * 2.0);
            }
             
            float noiseValue = noise(uv * 10.0 + time * 0.5) * 0.1;
            waterColor += noiseValue;
             
            float highlight = 0.0;
            if (abs(uv.y - surface) < 0.03) {
                highlight = 0.3 * (1.0 - abs(uv.y - surface) / 0.03);
            }
             
            float edgeLight = 0.0;
            float distToLeftEdge = (uv.x - leftEdge) / (rightEdge - leftEdge);
            if (distToLeftEdge < 0.1) {
                edgeLight = 0.2 * (1.0 - distToLeftEdge / 0.1);
            } else if (distToLeftEdge > 0.9) {
                edgeLight = 0.15 * ((distToLeftEdge - 0.9) / 0.1);
            }
            
            waterColor += highlight + edgeLight;
            
            return half4(half3(waterColor), 1.0);
        } else { 
            float3 glassColor = float3(0.85, 0.92, 0.95);
             
            float distToLeftEdge = (uv.x - leftEdge) / (rightEdge - leftEdge);
            if (distToLeftEdge < 0.15 && uv.y < 0.4) {
                float shine = 0.4 * (1.0 - distToLeftEdge / 0.15) * (1.0 - uv.y / 0.4);
                glassColor += shine;
            }
            
            return half4(half3(glassColor), 1.0);
        }
    }
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun WaterFillAnimationWithShader() {
    var isAnimating by remember { mutableStateOf(false) }

    val waterLevel by animateFloatAsState(
        targetValue = if (isAnimating) 0.9f else 0.1f,
        animationSpec = tween(durationMillis = 3000, easing = LinearEasing),
        label = "water_level"
    )

    val time by rememberInfiniteTransition(label = "time").animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "time"
    )

    val shader = remember { RuntimeShader(WATER_SHADER) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(300.dp, 450.dp)
        ) {
            shader.setFloatUniform("resolution", size.width, size.height)
            shader.setFloatUniform("time", time)
            shader.setFloatUniform("waterLevel", waterLevel)

            drawRect(
                brush = ShaderBrush(shader),
                size = size
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = { isAnimating = !isAnimating },
            modifier = Modifier
                .width(200.dp)
                .height(56.dp)
        ) {
            Text(
                text = if (isAnimating) "To'xtatish" else "Boshlash",
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 18.sp
                )
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "${(waterLevel * 100).toInt()}% to'ldi",
            style = androidx.compose.ui.text.TextStyle(
                fontSize = 24.sp,
                color = Color(0xFF0288D1),
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "AGSL Shader bilan",
            style = androidx.compose.ui.text.TextStyle(
                fontSize = 14.sp,
                color = Color.Gray
            )
        )
    }
}

@Composable
fun WaterFillAnimationWrapper() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        WaterFillAnimationWithShader()
    } else {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("AGSL Shader Android 13+ talab qiladi")
        }
    }
}