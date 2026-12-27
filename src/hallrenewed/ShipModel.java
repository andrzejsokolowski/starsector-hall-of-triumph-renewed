package hallrenewed;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import org.json.JSONArray;
import org.json.JSONObject;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

/**
 * One ship's 3D model on the graphics card. At most one exists: opening another frees the one before, the
 * museum frees it when it closes, and a watcher frees it when it has not been drawn for a second.
 * Nothing goes through the game's own texture list, which would keep it.
 */
final class ShipModel {

    private static final String LIST = "data/config/htr_models.csv";
    private static final String FOLDER = "data/models/";
    private static final int MAGIC = 0x484F5431;
    private static final int VERTEX_BYTES = 16;
    private static final int CHUNK = 1 << 18;
    private static final long IDLE_NANOS = 1_000_000_000L;

    private static Map<String, String> names;
    private static ShipModel current;

    /** For checks: models made and models freed since the game started. */
    static int made, freed;

    private final int width, height;
    private int vertices, indices, count, program, colorTex, glowTex, frame, target, depth;
    private long lastDrawn = System.nanoTime();
    private boolean gone;

    /** The model for a hull id, or null when the ship has none. */
    static String nameFor(String hullId) {
        if (names == null) {
            names = new HashMap<>();
            try {
                JSONArray rows = Global.getSettings().getMergedSpreadsheetDataForMod("hull id", LIST, "hall_of_triumph_renewed");
                for (int i = 0; i < rows.length(); i++) {
                    JSONObject row = rows.getJSONObject(i);
                    if (!row.getString("hull id").isEmpty()) names.put(row.getString("hull id").trim(), row.getString("model").trim());
                }
            } catch (Exception e) {
                Global.getLogger(ShipModel.class).error("Could not read " + LIST, e);
            }
        }
        return names.get(hullId);
    }

    /** Loads a model to draw at this size in pixels. Null when it can't be shown; the log says why. */
    static ShipModel open(String name, int width, int height) {
        freeCurrent();
        ShipModel model = new ShipModel(width, height);
        made++;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            model.load(name);
            current = model;
            Global.getSector().addTransientScript(new Watcher(model));
            return model;
        } catch (Throwable e) {
            Global.getLogger(ShipModel.class).error("Could not show the 3D model " + name, e);
            model.free();
            return null;
        } finally {
            GL11.glPopAttrib();
        }
    }

    static void freeCurrent() {
        if (current != null) current.free();
        current = null;
    }

    private ShipModel(int width, int height) {
        this.width = width;
        this.height = height;
    }

    boolean isGone() {
        return gone;
    }

    int picture() {
        lastDrawn = System.nanoTime();
        return target;
    }

    private void free() {
        if (gone) return;
        gone = true;
        freed++;
        if (frame != 0) GL30.glDeleteFramebuffers(frame);
        if (depth != 0) GL30.glDeleteRenderbuffers(depth);
        for (int texture : new int[]{target, colorTex, glowTex}) if (texture != 0) GL11.glDeleteTextures(texture);
        if (vertices != 0) GL15.glDeleteBuffers(vertices);
        if (indices != 0) GL15.glDeleteBuffers(indices);
        if (program != 0) GL20.glDeleteProgram(program);
    }

    // Loading. Everything goes through one small buffer, so a big ship needs no big block of memory.

    private void load(String name) throws Exception {
        ByteBuffer chunk = BufferUtils.createByteBuffer(CHUNK);
        loadMesh(FOLDER + name + ".mesh", chunk);
        colorTex = texture(FOLDER + name + "_color.jpg", chunk);
        glowTex = texture(FOLDER + name + "_glow.jpg", chunk);
        makeProgram();
        makeTarget();
    }

    private void loadMesh(String path, ByteBuffer chunk) throws Exception {
        byte[] data;
        try (InputStream in = Global.getSettings().openStream(path)) {
            data = in.readAllBytes();
        }
        // The file is big-endian, as Java reads it; the graphics card wants the machine's own order.
        ByteBuffer file = ByteBuffer.wrap(data);
        if (file.getInt() != MAGIC) throw new IllegalArgumentException(path + " is not a ship model");
        int vertexCount = file.getInt();
        count = file.getInt();
        file.getInt();

        vertices = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vertices);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, (long) vertexCount * VERTEX_BYTES, GL15.GL_STATIC_DRAW);
        long at = 0;
        chunk.clear();
        for (int i = 0; i < vertexCount; i++) {
            for (int k = 0; k < 4; k++) chunk.putShort(file.getShort());
            for (int k = 0; k < 4; k++) chunk.put(file.get());
            for (int k = 0; k < 2; k++) chunk.putShort(file.getShort());
            if (chunk.remaining() < VERTEX_BYTES || i == vertexCount - 1) at = send(GL15.GL_ARRAY_BUFFER, at, chunk);
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);

        indices = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, indices);
        GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, count * 4L, GL15.GL_STATIC_DRAW);
        at = 0;
        for (int i = 0; i < count; i++) {
            chunk.putInt(file.getInt());
            if (chunk.remaining() < 4 || i == count - 1) at = send(GL15.GL_ELEMENT_ARRAY_BUFFER, at, chunk);
        }
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, 0);
    }

    private static long send(int kind, long at, ByteBuffer chunk) {
        chunk.flip();
        int size = chunk.remaining();
        GL15.glBufferSubData(kind, at, chunk);
        chunk.clear();
        return at + size;
    }

    private static int texture(String path, ByteBuffer chunk) throws Exception {
        BufferedImage image;
        try (InputStream in = Global.getSettings().openStream(path)) {
            image = ImageIO.read(in);
        }
        int w = image.getWidth(), h = image.getHeight();
        int texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        int[] row = new int[w];
        int rows = Math.max(1, CHUNK / (w * 4));
        chunk.clear();
        for (int y = 0; y < h; y++) {
            // Pictures start at the top, textures at the bottom.
            image.getRGB(0, h - 1 - y, w, 1, row, 0, w);
            for (int c : row) chunk.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) 255);
            int filled = y % rows + 1;
            if (filled == rows || y == h - 1) {
                chunk.flip();
                GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, y + 1 - filled, w, filled, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, chunk);
                chunk.clear();
            }
        }
        image.flush();
        GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        return texture;
    }

    private void makeProgram() {
        program = GL20.glCreateProgram();
        shader(GL20.GL_VERTEX_SHADER, "attribute vec3 aPos; attribute vec3 aNormal; attribute vec2 aUv;"
                + " varying vec3 normal; varying vec3 place; varying vec2 uv;"
                + " void main() { normal = gl_NormalMatrix * aNormal; vec4 p = gl_ModelViewMatrix * vec4(aPos, 1.0);"
                + " place = p.xyz; uv = aUv; gl_Position = gl_ProjectionMatrix * p; }");
        shader(GL20.GL_FRAGMENT_SHADER, "uniform sampler2D color; uniform sampler2D glow;"
                + " varying vec3 normal; varying vec3 place; varying vec2 uv;"
                + " void main() { vec3 n = normalize(normal); vec3 eye = normalize(-place);"
                + " vec3 base = texture2D(color, uv).rgb; float lit = texture2D(glow, uv).r;"
                + " vec3 key = normalize(vec3(-0.5, 0.8, 0.6)); vec3 rim = normalize(vec3(0.7, 0.3, -0.5));"
                + " float k = max(dot(n, key), 0.0); float r = max(dot(n, rim), 0.0);"
                + " float s = pow(max(dot(n, normalize(key + eye)), 0.0), 40.0) * 0.3;"
                + " vec3 shaded = base * (vec3(0.20, 0.23, 0.30) + k * vec3(1.0, 0.94, 0.85) + r * vec3(0.35, 0.5, 0.8))"
                + " + s * vec3(1.0, 0.95, 0.85);"
                + " gl_FragColor = vec4(mix(shaded, base * 1.25, lit), 1.0); }");
        GL20.glBindAttribLocation(program, 0, "aPos");
        GL20.glBindAttribLocation(program, 1, "aNormal");
        GL20.glBindAttribLocation(program, 2, "aUv");
        GL20.glLinkProgram(program);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == 0) {
            throw new IllegalStateException(GL20.glGetProgramInfoLog(program, 1000));
        }
    }

    private void shader(int kind, String code) {
        int shader = GL20.glCreateShader(kind);
        GL20.glShaderSource(shader, code);
        GL20.glCompileShader(shader);
        GL20.glAttachShader(program, shader);
        GL20.glDeleteShader(shader);
    }

    private void makeTarget() {
        int before = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        target = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, target);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        depth = GL30.glGenRenderbuffers();
        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, depth);
        GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, 0x81A6, width, height); // GL_DEPTH_COMPONENT24
        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, 0);
        frame = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, frame);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, target, 0);
        GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL30.GL_RENDERBUFFER, depth);
        boolean complete = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) == GL30.GL_FRAMEBUFFER_COMPLETE;
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, before);
        if (!complete) throw new IllegalStateException("the graphics card refused the picture");
    }

    /** Draws the ship into its own picture. Only needed when the view changed. */
    void draw(float yaw, float pitch, float distance) {
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushClientAttrib(GL11.GL_ALL_CLIENT_ATTRIB_BITS);
        int before = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, frame);
        GL11.glViewport(0, 0, width, height);
        for (int state : new int[]{GL11.GL_SCISSOR_TEST, GL11.GL_STENCIL_TEST, GL11.GL_BLEND, GL11.GL_ALPHA_TEST, GL11.GL_CULL_FACE}) {
            GL11.glDisable(state);
        }
        GL11.glColorMask(true, true, true, true);
        GL11.glDepthMask(true);
        GL11.glClearColor(0f, 0f, 0f, 0f);
        GL11.glClearDepth(1);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        float f = 0.35f;
        FloatBuffer lens = BufferUtils.createFloatBuffer(16);
        lens.put(new float[]{height / (f * width), 0, 0, 0, 0, 1 / f, 0, 0, 0, 0, -101f / 99f, -1, 0, 0, -200f / 99f, 0}).flip();
        GL11.glLoadMatrix(lens);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glTranslatef(0f, 0f, -distance);
        GL11.glRotatef(pitch, 1f, 0f, 0f);
        GL11.glRotatef(yaw, 0f, 1f, 0f);
        GL11.glRotatef(-90f, 1f, 0f, 0f);
        GL11.glScalef(5.7f, 5.7f, 5.7f);

        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "color"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "glow"), 1);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, glowTex);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, colorTex);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vertices);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, indices);
        for (int i = 0; i < 3; i++) GL20.glEnableVertexAttribArray(i);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_SHORT, true, VERTEX_BYTES, 0L);
        GL20.glVertexAttribPointer(1, 3, GL11.GL_BYTE, true, VERTEX_BYTES, 8L);
        GL20.glVertexAttribPointer(2, 2, GL11.GL_SHORT, true, VERTEX_BYTES, 12L);
        GL11.glDrawElements(GL11.GL_TRIANGLES, count, GL11.GL_UNSIGNED_INT, 0L);
        for (int i = 0; i < 3; i++) GL20.glDisableVertexAttribArray(i);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL20.glUseProgram(0);

        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, before);
        GL11.glPopClientAttrib();
        GL11.glPopAttrib();
    }

    /** Frees the model if the screen went away without saying so. Never saved. */
    private static final class Watcher implements EveryFrameScript {
        private final ShipModel model;

        Watcher(ShipModel model) {
            this.model = model;
        }

        @Override
        public boolean isDone() {
            return model.gone;
        }

        @Override
        public boolean runWhilePaused() {
            return true;
        }

        @Override
        public void advance(float amount) {
            if (!model.gone && System.nanoTime() - model.lastDrawn > IDLE_NANOS) {
                if (current == model) freeCurrent();
                else model.free();
            }
        }
    }
}
