package paulscode.sound;

public class ListenerData {
    public Vector3D position;
    public Vector3D lookAt;
    public Vector3D up;
    public Vector3D velocity;
    public float angle;

    public ListenerData() {
        position = new Vector3D(0.0F, 0.0F, 0.0F);
        lookAt = new Vector3D(0.0F, 0.0F, -1.0F);
        up = new Vector3D(0.0F, 1.0F, 0.0F);
        velocity = new Vector3D(0.0F, 0.0F, 0.0F);
    }

    public ListenerData(float px, float py, float pz, float lx, float ly, float lz,
                        float ux, float uy, float uz, float angle) {
        this();
        setData(px, py, pz, lx, ly, lz, ux, uy, uz, angle);
    }

    public ListenerData(Vector3D position, Vector3D lookAt, Vector3D up, float angle) {
        this();
        setData(position, lookAt, up, angle);
    }

    public void setData(float px, float py, float pz, float lx, float ly, float lz,
                        float ux, float uy, float uz, float angle) {
        setPosition(px, py, pz);
        setOrientation(lx, ly, lz, ux, uy, uz);
        this.angle = angle;
    }

    public void setData(Vector3D position, Vector3D lookAt, Vector3D up, float angle) {
        setPosition(position);
        setOrientation(lookAt, up);
        this.angle = angle;
    }

    public void setData(ListenerData data) {
        setData(data.position, data.lookAt, data.up, data.angle);
    }

    public void setPosition(float x, float y, float z) {
        position = new Vector3D(x, y, z);
    }

    public void setPosition(Vector3D position) {
        this.position = new Vector3D(position.x, position.y, position.z);
    }

    public void setOrientation(float lx, float ly, float lz, float ux, float uy, float uz) {
        lookAt = new Vector3D(lx, ly, lz);
        up = new Vector3D(ux, uy, uz);
        lookAt.normalize();
        up.normalize();
    }

    public void setOrientation(Vector3D lookAt, Vector3D up) {
        setOrientation(lookAt.x, lookAt.y, lookAt.z, up.x, up.y, up.z);
    }

    public void setVelocity(Vector3D velocity) {
        setVelocity(velocity.x, velocity.y, velocity.z);
    }

    public void setVelocity(float x, float y, float z) {
        velocity = new Vector3D(x, y, z);
    }

    public void setAngle(float angle) {
        this.angle = angle;
    }
}
