package paulscode.sound;

public class Vector3D implements Cloneable {
    public volatile float x;
    public volatile float y;
    public volatile float z;

    public Vector3D() {
        this(0.0F, 0.0F, 0.0F);
    }

    public Vector3D(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public Vector3D clone() {
        return new Vector3D(x, y, z);
    }

    public Vector3D cross(Vector3D a, Vector3D b) {
        x = a.y * b.z - a.z * b.y;
        y = a.z * b.x - a.x * b.z;
        z = a.x * b.y - a.y * b.x;
        return this;
    }

    public Vector3D cross(Vector3D a) {
        return cross(this, a);
    }

    public float dot(Vector3D a, Vector3D b) {
        return a.x * b.x + a.y * b.y + a.z * b.z;
    }

    public float dot(Vector3D a) {
        return dot(this, a);
    }

    public Vector3D add(Vector3D a, Vector3D b) {
        x = a.x + b.x;
        y = a.y + b.y;
        z = a.z + b.z;
        return this;
    }

    public Vector3D add(Vector3D a) {
        return add(this, a);
    }

    public Vector3D subtract(Vector3D a, Vector3D b) {
        x = a.x - b.x;
        y = a.y - b.y;
        z = a.z - b.z;
        return this;
    }

    public Vector3D subtract(Vector3D a) {
        return subtract(this, a);
    }

    public float length() {
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    public void normalize() {
        float length = length();
        if (length != 0.0F) {
            x /= length;
            y /= length;
            z /= length;
        }
    }

    @Override
    public String toString() {
        return "Vector3D(" + x + ", " + y + ", " + z + ")";
    }
}
