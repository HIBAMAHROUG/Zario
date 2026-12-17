package com.zario.game

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.opengles.GL10

class GameGLView(context: Context, private val episode: Int) : GLSurfaceView(context), GLSurfaceView.Renderer {
    private val level = Level.generate(episode)
    @Volatile private var playerX = 2f
    @Volatile private var playerY = 9.05f
    @Volatile private var playerFacing = 1
    @Volatile private var cameraX = 0f
    private var renderedCameraX = 0f
    private var coins = 0
    private var time = 0f

    private val vertices: FloatBuffer
    private val normals: FloatBuffer
    private var program = 0
    private var positionHandle = 0
    private var normalHandle = 0
    private var mvpHandle = 0
    private var modelHandle = 0
    private var colorHandle = 0
    private var lightHandle = 0

    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setPreserveEGLContextOnPause(true)
        holder.setFormat(android.graphics.PixelFormat.RGBA_8888)
        setRenderer(this)
        renderMode = RENDERMODE_CONTINUOUSLY

        val cube = floatArrayOf(
            -0.5f,-0.5f,-0.5f,  0.5f,-0.5f,-0.5f,  0.5f, 0.5f,-0.5f, -0.5f,-0.5f,-0.5f,  0.5f, 0.5f,-0.5f, -0.5f, 0.5f,-0.5f,
             0.5f,-0.5f, 0.5f, -0.5f,-0.5f, 0.5f, -0.5f, 0.5f, 0.5f,  0.5f,-0.5f, 0.5f, -0.5f, 0.5f, 0.5f,  0.5f, 0.5f, 0.5f,
            -0.5f,-0.5f, 0.5f, -0.5f,-0.5f,-0.5f, -0.5f, 0.5f,-0.5f, -0.5f,-0.5f, 0.5f, -0.5f, 0.5f,-0.5f, -0.5f, 0.5f, 0.5f,
             0.5f,-0.5f,-0.5f,  0.5f,-0.5f, 0.5f,  0.5f, 0.5f, 0.5f,  0.5f,-0.5f,-0.5f,  0.5f, 0.5f, 0.5f,  0.5f, 0.5f,-0.5f,
            -0.5f, 0.5f,-0.5f,  0.5f, 0.5f,-0.5f,  0.5f, 0.5f, 0.5f, -0.5f, 0.5f,-0.5f,  0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f,
            -0.5f,-0.5f,-0.5f, -0.5f,-0.5f, 0.5f,  0.5f,-0.5f, 0.5f, -0.5f,-0.5f,-0.5f,  0.5f,-0.5f, 0.5f,  0.5f,-0.5f,-0.5f
        )
        val normalArray = floatArrayOf(
             0f,0f,-1f, 0f,0f,-1f, 0f,0f,-1f, 0f,0f,-1f, 0f,0f,-1f, 0f,0f,-1f,
             0f,0f, 1f, 0f,0f, 1f, 0f,0f, 1f, 0f,0f, 1f, 0f,0f, 1f, 0f,0f, 1f,
            -1f,0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,0f,0f,
             1f,0f,0f, 1f,0f,0f, 1f,0f,0f, 1f,0f,0f, 1f,0f,0f, 1f,0f,0f,
             0f,1f,0f, 0f,1f,0f, 0f,1f,0f, 0f,1f,0f, 0f,1f,0f, 0f,1f,0f,
             0f,-1f,0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,0f,0f,-1f,0f
        )
        vertices = ByteBuffer.allocateDirect(cube.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(cube); position(0) }
        normals = ByteBuffer.allocateDirect(normalArray.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(normalArray); position(0) }
    }

    fun setWorldState(x: Float, y: Float, facing: Int, camera: Float) {
        playerX = x
        playerY = y
        playerFacing = facing
        cameraX = camera
    }

    override fun onSurfaceCreated(gl: GL10?, config: javax.microedition.khronos.egl.EGLConfig?) {
        GLES20.glClearColor(0.74f, 0.57f, 0.32f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        val vertexShader = """
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            uniform mat4 uMvp;
            uniform mat4 uModel;
            varying vec3 vNormal;
            varying vec3 vWorld;
            void main() {
                vec4 world = uModel * vec4(aPosition, 1.0);
                vWorld = world.xyz;
                vNormal = mat3(uModel) * aNormal;
                gl_Position = uMvp * vec4(aPosition, 1.0);
            }
        """.trimIndent()
        val fragmentShader = """
            precision mediump float;
            uniform vec3 uColor;
            uniform vec3 uLight;
            varying vec3 vNormal;
            varying vec3 vWorld;
            void main() {
                vec3 normal = normalize(vNormal);
                vec3 lightDir = normalize(uLight - vWorld);
                float diffuse = max(dot(normal, lightDir), 0.0);
                float rim = pow(1.0 - max(dot(normal, normalize(vec3(0.0, 1.0, 4.0) - vWorld)), 0.0), 3.0);
                vec3 lit = uColor * (0.38 + diffuse * 0.62) + rim * vec3(0.12);
                gl_FragColor = vec4(lit, 1.0);
            }
        """.trimIndent()

        program = GLES20.glCreateProgram()
        val vs = compile(GLES20.GL_VERTEX_SHADER, vertexShader)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, fragmentShader)
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        normalHandle = GLES20.glGetAttribLocation(program, "aNormal")
        mvpHandle = GLES20.glGetUniformLocation(program, "uMvp")
        modelHandle = GLES20.glGetUniformLocation(program, "uModel")
        colorHandle = GLES20.glGetUniformLocation(program, "uColor")
        lightHandle = GLES20.glGetUniformLocation(program, "uLight")
    }

    private fun compile(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        return shader
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val ratio = width.toFloat() / height.toFloat()
        Matrix.perspectiveM(projection, 0, 55f, ratio, 0.1f, 100f)
    }

    override fun onDrawFrame(gl: GL10?) {
        time += 0.016f
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)

        renderedCameraX += (cameraX - renderedCameraX) * 0.08f
        val centerX = renderedCameraX + 7f
        val eyeX = centerX
        val eyeY = 6.2f
        val eyeZ = 14f
        Matrix.setLookAtM(view, 0, eyeX, eyeY, eyeZ, centerX, 5.2f, 0f, 0f, 1f, 0f)

        val visibleStart = renderedCameraX.toInt().coerceAtLeast(0) - 2
        val visibleEnd = visibleStart + 24
        for (col in visibleStart..visibleEnd) {
            if (col < 0 || col >= level.cols) continue
            for (row in 0 until level.rows) {
                val ch = level.at(col, row)
                if (ch == ' ') continue
                val y = 10f - row
                val color = when (ch) {
                    '#' -> floatArrayOf(0.67f, 0.43f, 0.22f)
                    'B' -> floatArrayOf(0.62f, 0.25f, 0.12f)
                    'P' -> floatArrayOf(0.78f, 0.58f, 0.30f)
                    '^' -> floatArrayOf(0.55f, 0.55f, 0.52f)
                    'c' -> floatArrayOf(1f, 0.72f, 0.05f)
                    else -> continue
                }
                val bob = if (ch == 'c') kotlin.math.sin(time * 4f + col) * 0.12f else 0f
                drawCube(col.toFloat(), y + bob, 0f, if (ch == 'c') 0.42f else 0.92f,
                    if (ch == 'c') 0.42f else 0.92f, if (ch == 'c') 0.42f else 0.92f, color)
            }
        }

        drawCube(playerX, 10f - playerY, 0.15f, 0.72f, 0.95f, 0.72f,
            floatArrayOf(0.10f, 0.28f, 0.62f))

        // A small warm model segment makes Zario recognizable from the 3D camera.
        drawCube(playerX, 10f - playerY - 0.32f, 0.16f, 0.60f, 0.52f, 0.60f,
            floatArrayOf(0.78f, 0.55f, 0.34f))

        GLES20.glDisable(GLES20.GL_CULL_FACE)
    }

    private fun drawCube(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, color: FloatArray) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.scaleM(model, 0, sx, sy, sz)
        Matrix.multiplyMM(mvp, 0, view, 0, model, 0)
        Matrix.multiplyMM(mvp, 0, projection, 0, mvp, 0)

        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(modelHandle, 1, false, model, 0)
        GLES20.glUniform3fv(colorHandle, 1, color, 0)
        GLES20.glUniform3f(lightHandle, renderedCameraX + 5f, 12f, 8f)

        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glEnableVertexAttribArray(normalHandle)
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 12, vertices)
        GLES20.glVertexAttribPointer(normalHandle, 3, GLES20.GL_FLOAT, false, 12, normals)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
        GLES20.glDisableVertexAttribArray(positionHandle)
        GLES20.glDisableVertexAttribArray(normalHandle)
    }
}
