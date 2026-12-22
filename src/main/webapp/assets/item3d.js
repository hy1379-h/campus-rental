/*
 * 校园易租 · 3D 展示
 * 纯 Three.js 程序化建模，不依赖任何外部接口；按物品标题/品类选择对应模型。
 */
(function () {
    var host = document.getElementById('stage3d');
    if (!host || !window.THREE) { return; }
    var T = window.THREE;
    var IS_AI = !!host.getAttribute('data-model-url');
    host.innerHTML = '';
    var renderer;
    try {
        renderer = new T.WebGLRenderer({ antialias: true, alpha: true });
    } catch (e) {
        fail();
        return;
    }
    function fail() {
        host.innerHTML = '<div style="position:absolute;inset:0;display:flex;align-items:center;justify-content:center;color:#6b6257;font-size:13px;">当前环境不支持 WebGL，请查看实拍照片。</div>';
        if (window.crShowPhotoTab) { window.crShowPhotoTab(); }
    }

    var stage = host;
    var W = function () { return Math.max(300, stage.clientWidth); };
    var H = function () { return Math.max(300, stage.clientHeight); };
    // 限制像素比，避免 2K/4K 屏上几何+阴影渲染量翻倍
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.5));
    renderer.setSize(W(), H());
    renderer.shadowMap.enabled = true;
    renderer.shadowMap.type = T.PCFSoftShadowMap;
    renderer.outputEncoding = T.sRGBEncoding;
    renderer.toneMapping = T.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.08;
    renderer.setClearColor(0x000000, 0);
    stage.appendChild(renderer.domElement);

    var scene = new T.Scene();
    var camera = new T.PerspectiveCamera(30, W() / H(), 0.1, 80);
    var camDist = 7.6;
    camera.position.set(0, 1.95, camDist);
    camera.lookAt(0, 1.12, 0);

    scene.add(new T.HemisphereLight(0xfff8ee, 0x6f685c, 0.38));
    scene.add(new T.AmbientLight(0xffffff, 0.07));

    var key = new T.DirectionalLight(0xfff1dd, 1.85);
    key.position.set(4.5, 8, 6.5);
    key.castShadow = true;
    key.shadow.mapSize.set(1024, 1024);
    key.shadow.camera.left = -6; key.shadow.camera.right = 6;
    key.shadow.camera.top = 6; key.shadow.camera.bottom = -6;
    key.shadow.camera.near = 0.5; key.shadow.camera.far = 30;
    key.shadow.bias = -0.0006;
    key.shadow.radius = 4;
    scene.add(key);

    var fill = new T.DirectionalLight(0xcfdfff, 0.34);
    fill.position.set(-6, 3.5, 4);
    scene.add(fill);
    var rim = new T.DirectionalLight(0xffffff, 0.8);
    rim.position.set(-3, 4.5, -6);
    scene.add(rim);

    // 简易棚拍环境反射：让镜头、金属和玻璃有高光层次
    try {
        var envScene = new T.Scene();
        var envGeo = new T.SphereGeometry(30, 32, 24);
        var envPos = envGeo.attributes.position;
        var envCols = [];
        for (var ei = 0; ei < envPos.count; ei++) {
            var ey = Math.max(0, Math.min(1, (envPos.getY(ei) / 30 + 1) / 2));
            envCols.push(ey * 0.95, ey * 0.93, ey * 0.88);
        }
        envGeo.setAttribute('color', new T.Float32BufferAttribute(envCols, 3));
        envScene.add(new T.Mesh(envGeo, new T.MeshBasicMaterial({ side: T.BackSide, vertexColors: true })));
        function envPanel(w, h, c, x, y, z, ry, rx) {
            var m = new T.Mesh(new T.PlaneGeometry(w, h), new T.MeshBasicMaterial({ color: c, side: T.DoubleSide }));
            m.position.set(x, y, z);
            m.rotation.set(rx || 0, ry || 0, 0);
            envScene.add(m);
        }
        envPanel(18, 10, 0xffffff, -10, 9, 10, 0.6, 0.5);
        envPanel(12, 8, 0xfff2dd, 12, 6, -6, -0.8, 0.2);
        envPanel(16, 5, 0x8fa7c9, 0, -6, 0, 0, -1.1);
        var pmrem = new T.PMREMGenerator(renderer);
        scene.environment = pmrem.fromScene(envScene, 0.04).texture;
        pmrem.dispose();
    } catch (ignoreEnv) { }

    var floorMat = new T.MeshStandardMaterial({ color: new T.Color(0x1b2320).convertSRGBToLinear(), roughness: 0.92, metalness: 0 });
    var floor = new T.Mesh(new T.CircleGeometry(7, 64), floorMat);
    floor.rotation.x = -Math.PI / 2;
    floor.receiveShadow = true;
    scene.add(floor);

    var pedMat = new T.MeshStandardMaterial({ color: new T.Color(0x232d28).convertSRGBToLinear(), roughness: 0.8, metalness: 0.05 });
    var ped = new T.Mesh(new T.CylinderGeometry(2.02, 2.12, 0.14, 72), pedMat);
    ped.position.y = 0.07;
    ped.receiveShadow = true;
    ped.castShadow = true;
    scene.add(ped);
    var pedEdge = new T.Mesh(new T.TorusGeometry(2.02, 0.012, 8, 96),
            new T.MeshStandardMaterial({ color: new T.Color(0x7e8c82).convertSRGBToLinear(), roughness: 0.55, metalness: 0.55 }));
    pedEdge.rotation.x = Math.PI / 2;
    pedEdge.position.y = 0.141;
    scene.add(pedEdge);

    var world = new T.Group();
    world.position.y = 0.14;
    scene.add(world);

    // ---------------------------------------------------------------- materials
    function std(c, rough, metal) {
        return new T.MeshStandardMaterial({
            color: new T.Color(c).convertSRGBToLinear(),
            roughness: rough == null ? 0.68 : rough,
            metalness: metal == null ? 0.1 : metal
        });
    }
    var matBlack = std(0x1b1c1f, 0.5, 0.35);
    var matDark = std(0x101114, 0.4, 0.55);
    var matMetal = std(0x9a9fa6, 0.28, 0.9);
    var matSteel = std(0x686e78, 0.35, 0.8);
    var matPaper = std(0xf0ebdf, 0.92, 0);
    var matWood = std(0xb87b40, 0.68, 0.03);
    var matNavy = std(0x26324c, 0.8, 0.02);
    var matRed = std(0xb3261e, 0.55, 0.1);
    var matOlive = std(0x75845f, 0.95, 0);
    var matGreen = std(0x476a58, 0.95, 0);
    var matGlass = new T.MeshPhysicalMaterial({
        color: new T.Color(0x0b1e38).convertSRGBToLinear(), metalness: 0.55, roughness: 0.04,
        clearcoat: 1, clearcoatRoughness: 0.03, reflectivity: 0.9
    });

    // ---------------------------------------------------------------- primitives
    function roundedShape(w, h, r) {
        var s = new T.Shape();
        var x = -w / 2, y = -h / 2;
        s.moveTo(x + r, y);
        s.lineTo(x + w - r, y);
        s.quadraticCurveTo(x + w, y, x + w, y + r);
        s.lineTo(x + w, y + h - r);
        s.quadraticCurveTo(x + w, y + h, x + w - r, y + h);
        s.lineTo(x + r, y + h);
        s.quadraticCurveTo(x, y + h, x, y + h - r);
        s.lineTo(x, y + r);
        s.quadraticCurveTo(x, y, x + r, y);
        return s;
    }
    function rboxGeo(w, h, d, r) {
        r = Math.min(r, w / 2 - 0.01, h / 2 - 0.01, d / 2 - 0.01);
        var b = Math.min(0.035, r, d / 4);
        var geo = new T.ExtrudeGeometry(roundedShape(w - 2 * b, h - 2 * b, Math.max(0.01, r - b)), {
            depth: Math.max(0.01, d - 2 * b), bevelEnabled: true, bevelSegments: 3,
            steps: 1, bevelSize: b, bevelThickness: b, curveSegments: 12
        });
        geo.center();
        return geo;
    }
    function mesh(g, geo, mat, x, y, z, rx, ry, rz) {
        var m = new T.Mesh(geo, mat);
        m.position.set(x || 0, y || 0, z || 0);
        if (rx || ry || rz) { m.rotation.set(rx || 0, ry || 0, rz || 0); }
        m.castShadow = true;
        m.receiveShadow = true;
        g.add(m);
        return m;
    }
    function rb(g, w, h, d, r, mat, x, y, z, rx, ry, rz) {
        return mesh(g, rboxGeo(w, h, d, r), mat, x, y, z, rx, ry, rz);
    }
    function bx(g, w, h, d, mat, x, y, z, rx, ry, rz) {
        return mesh(g, new T.BoxGeometry(w, h, d), mat, x, y, z, rx, ry, rz);
    }
    function cy(g, rt, rbt, h, mat, x, y, z, rx, ry, rz, seg) {
        return mesh(g, new T.CylinderGeometry(rt, rbt, h, seg || 32), mat, x, y, z, rx, ry, rz);
    }
    function sp(g, r, mat, x, y, z, sx, sy, sz) {
        var m = mesh(g, new T.SphereGeometry(r, 24, 18), mat, x, y, z);
        if (sx || sy || sz) { m.scale.set(sx || 1, sy || 1, sz || 1); }
        return m;
    }
    function tor(g, r, tube, mat, x, y, z, rx, ry, rz) {
        return mesh(g, new T.TorusGeometry(r, tube, 10, 40), mat, x, y, z, rx, ry, rz);
    }
    function rod(g, a, b, radius, mat, seg) {
        var va = new T.Vector3(a[0], a[1], a[2]);
        var vb = new T.Vector3(b[0], b[1], b[2]);
        var dir = new T.Vector3().subVectors(vb, va);
        var len = dir.length();
        var m = new T.Mesh(new T.CylinderGeometry(radius, radius, len, seg || 10), mat);
        m.position.copy(va).add(vb).multiplyScalar(0.5);
        m.quaternion.setFromUnitVectors(new T.Vector3(0, 1, 0), dir.clone().normalize());
        m.castShadow = true;
        m.receiveShadow = true;
        g.add(m);
        return m;
    }

    // ---------------------------------------------------------------- models
    function buildCamera() {
        var g = new T.Group();
        rb(g, 2.3, 1.3, 0.64, 0.16, matBlack, 0, 1.12, 0);
        rb(g, 0.62, 1.24, 0.84, 0.18, matBlack, 0.94, 1.1, 0.12);
        rb(g, 0.84, 0.4, 0.56, 0.12, matBlack, -0.05, 1.86, 0);
        rb(g, 2.16, 0.14, 0.58, 0.06, matDark, 0, 1.79, 0);
        rb(g, 2.05, 0.09, 0.52, 0.04, matDark, 0, 0.46, 0);

        var lg = new T.Group();
        lg.position.set(0.02, 1.12, 0.32);
        g.add(lg);
        cy(lg, 0.68, 0.7, 0.6, matMetal, 0, 0, 0.38, Math.PI / 2, 0, 0, 48);
        cy(lg, 0.66, 0.68, 0.16, matDark, 0, 0, 0.74, Math.PI / 2, 0, 0, 48);
        cy(lg, 0.56, 0.58, 0.1, matMetal, 0, 0, 0.84, Math.PI / 2, 0, 0, 48);
        tor(lg, 0.57, 0.035, matMetal, 0, 0, 0.9);
        cy(lg, 0.49, 0.49, 0.04, matGlass, 0, 0, 0.91, Math.PI / 2, 0, 0, 48);
        tor(lg, 0.38, 0.015, matDark, 0, 0, 0.94);
        sp(lg, 0.12, matGlass, 0.16, 0.14, 0.935, 1, 1, 0.35);

        cy(g, 0.14, 0.14, 0.12, matMetal, 0.86, 1.93, 0.14, 0, 0, 0, 24);
        cy(g, 0.16, 0.16, 0.1, matMetal, -0.78, 1.91, 0.05, 0, 0, 0, 24);
        cy(g, 0.11, 0.11, 0.14, matMetal, -0.42, 1.94, 0.05, 0, 0, 0, 24);
        rb(g, 0.34, 0.06, 0.28, 0.02, matMetal, 0, 2.06, 0.02);
        sp(g, 0.08, matMetal, 1.19, 1.45, 0);
        sp(g, 0.08, matMetal, -1.19, 1.45, 0);
        rb(g, 0.42, 0.18, 0.03, 0.02, matDark, -0.52, 1.44, 0.335);
        rb(g, 0.22, 0.06, 0.03, 0.01, std(0x9a9fa6, 0.3, 0.8), -0.52, 1.44, 0.352);
        // 肩带
        rod(g, [-1.2, 1.45, 0], [-1.45, 0.95, 0.1], 0.035, matDark, 8);
        rod(g, [1.2, 1.45, 0], [1.45, 0.95, 0.1], 0.035, matDark, 8);
        return g;
    }

    function buildDrone() {
        var g = new T.Group();
        var body = std(0x282b2f, 0.5, 0.38);
        var shell = std(0xd6d9dc, 0.4, 0.16);
        rb(g, 1.15, 0.3, 0.82, 0.12, body, 0, 1.35, 0);
        rb(g, 0.9, 0.22, 0.66, 0.1, shell, 0, 1.58, 0);
        rb(g, 0.4, 0.34, 0.36, 0.08, matDark, 0, 1.08, 0.47);
        cy(g, 0.16, 0.17, 0.16, matDark, 0, 1.08, 0.68, Math.PI / 2, 0, 0, 24);
        cy(g, 0.11, 0.11, 0.03, std(0x1d4b7a, 0.1, 0.9), 0, 1.08, 0.77, Math.PI / 2, 0, 0, 24);

        var ends = [[1, 1], [-1, 1], [1, -1], [-1, -1]];
        var blades = [];
        for (var i = 0; i < ends.length; i++) {
            var sx = ends[i][0], sz = ends[i][1];
            var ex = sx * 1.35, ez = sz * 1.35;
            var ang = -Math.atan2(ez, ex);
            bx(g, 1.36, 0.07, 0.13, body, ex / 2, 1.35, ez / 2, 0, ang, 0);
            cy(g, 0.16, 0.17, 0.25, matDark, ex, 1.4, ez, 0, 0, 0, 24);
            cy(g, 0.08, 0.09, 0.06, matMetal, ex, 1.55, ez, 0, 0, 0, 20);
            var pg = new T.Group();
            pg.position.set(ex, 1.61, ez);
            var b1 = bx(pg, 1.1, 0.018, 0.09, std(0x42464b, 0.55, 0.25), 0, 0, 0, 0, 0.35 + i * 0.5, 0);
            var b2 = bx(pg, 1.1, 0.018, 0.09, std(0x42464b, 0.55, 0.25), 0, 0.005, 0, 0, 0.35 + i * 0.5 + Math.PI / 2, 0);
            b1.castShadow = false; b2.castShadow = false;
            blades.push(pg);
            g.add(pg);
            rod(g, [ex * 0.86, 1.35, ez * 0.86], [ex * 0.93, 0.5, ez * 0.93], 0.025, matSteel, 8);
        }
        g.userData.blades = blades;
        return g;
    }

    function buildTent() {
        var g = new T.Group();
        var shape = new T.Shape();
        shape.moveTo(-1.55, 0);
        shape.lineTo(1.55, 0);
        shape.lineTo(0, 1.82);
        shape.closePath();
        var geo = new T.ExtrudeGeometry(shape, { depth: 3.0, bevelEnabled: true, bevelSize: 0.05, bevelThickness: 0.05, bevelSegments: 2, steps: 1 });
        geo.translate(0, 0, -1.5);
        var fabric = std(0x778668, 0.96, 0);
        fabric.side = T.DoubleSide;
        mesh(g, geo, fabric, 0, 0.04, 0);
        var door = new T.Shape();
        door.moveTo(-0.5, 0);
        door.lineTo(0.5, 0);
        door.lineTo(0, 1.28);
        door.closePath();
        var dmMat = std(0x262c23, 0.95, 0);
        dmMat.side = T.DoubleSide;
        var dm = mesh(g, new T.ShapeGeometry(door), dmMat, 0, 0.05, 1.62);
        var innerMat = new T.MeshBasicMaterial({ color: new T.Color(0x352f25).convertSRGBToLinear(), side: T.DoubleSide });
        var inner = mesh(g, new T.ShapeGeometry(door), innerMat, 0, 0.05, 1.615);
        inner.scale.set(0.82, 0.82, 1);
        // 卷起的门帘
        cy(g, 0.075, 0.075, 1.05, std(0xd7cbb4, 0.9, 0), 0.68, 0.14, 1.64, 0, 0, Math.PI / 2 + 0.15, 16);
        // 地垫
        rb(g, 3.7, 0.04, 3.7, 0.02, std(0xcabfa8, 0.95, 0), 0, 0.02, 0);
        // 风绳与地钉
        rod(g, [0, 1.8, 0], [0, 1.99, 0], 0.022, matSteel, 8);
        rod(g, [-1.55, 0.08, 1.5], [-2.15, 0.02, 2.15], 0.012, std(0xd9d0bf, 0.9, 0), 6);
        rod(g, [1.55, 0.08, 1.5], [2.15, 0.02, 2.15], 0.012, std(0xd9d0bf, 0.9, 0), 6);
        // 门里的小灯
        var lamp = new T.Mesh(new T.SphereGeometry(0.07, 16, 12), new T.MeshStandardMaterial({ color: 0xffd58a, emissive: 0xffae55, emissiveIntensity: 1.7 }));
        lamp.position.set(0.0, 0.86, 1.22);
        g.add(lamp);
        return g;
    }

    function buildSuit() {
        var g = new T.Group();
        var navyLight = std(0x2e3d5c, 0.8, 0.02);
        var shirt = std(0xf2efe8, 0.8, 0);
        rb(g, 1.5, 1.62, 0.55, 0.16, matNavy, 0, 1.5, 0);
        rb(g, 0.42, 1.35, 0.5, 0.16, matNavy, 0.92, 1.45, 0, 0, 0, 0.08);
        rb(g, 0.42, 1.35, 0.5, 0.16, matNavy, -0.92, 1.45, 0, 0, 0, -0.08);
        rb(g, 0.44, 0.36, 0.36, 0.12, matNavy, 0.74, 2.07, 0);
        rb(g, 0.44, 0.36, 0.36, 0.12, matNavy, -0.74, 2.07, 0);
        rb(g, 0.46, 0.52, 0.08, 0.03, shirt, 0, 2.02, 0.31);
        rb(g, 0.14, 0.85, 0.05, 0.02, std(0x2f5a4d, 0.7, 0.06), 0, 1.62, 0.37);
        rb(g, 0.18, 0.16, 0.08, 0.03, std(0x2f5a4d, 0.7, 0.06), 0, 2.07, 0.38);
        rb(g, 0.28, 1.05, 0.06, 0.025, navyLight, 0.28, 1.72, 0.32, 0, 0, -0.32);
        rb(g, 0.28, 1.05, 0.06, 0.025, navyLight, -0.28, 1.72, 0.32, 0, 0, 0.32);
        sp(g, 0.045, std(0x10151f, 0.5, 0.2), 0.08, 1.08, 0.36);
        sp(g, 0.045, std(0x10151f, 0.5, 0.2), 0.08, 0.86, 0.36);
        rb(g, 0.16, 0.7, 0.04, 0.015, std(0x202b40, 0.8, 0), 0.62, 1.15, 0.3);
        rb(g, 0.16, 0.7, 0.04, 0.015, std(0x202b40, 0.8, 0), -0.62, 1.15, 0.3);
        // 衣架
        rb(g, 1.45, 0.07, 0.07, 0.02, matWood, 0, 2.4, 0);
        rod(g, [-0.72, 2.4, 0], [0, 2.55, 0], 0.035, matWood, 10);
        rod(g, [0.72, 2.4, 0], [0, 2.55, 0], 0.035, matWood, 10);
        tor(g, 0.12, 0.022, matSteel, 0, 2.7, 0);
        return g;
    }

    function buildProjector() {
        var g = new T.Group();
        var white = std(0xe9e5db, 0.55, 0.08);
        var grey = std(0xcfcabf, 0.55, 0.08);
        rb(g, 2.0, 0.74, 1.3, 0.16, white, 0, 0.98, 0);
        rb(g, 1.55, 0.07, 1.0, 0.04, grey, 0, 1.38, 0);
        rb(g, 1.9, 0.08, 1.2, 0.04, matDark, 0, 0.6, 0);
        // 镜头
        var lens = new T.Group();
        lens.position.set(-0.52, 0.98, 0.66);
        g.add(lens);
        cy(lens, 0.3, 0.32, 0.18, matDark, 0, 0, 0.04, Math.PI / 2, 0, 0, 40);
        cy(lens, 0.26, 0.27, 0.14, matMetal, 0, 0, 0.15, Math.PI / 2, 0, 0, 40);
        cy(lens, 0.21, 0.21, 0.03, matGlass, 0, 0, 0.225, Math.PI / 2, 0, 0, 40);
        tor(lens, 0.22, 0.025, matDark, 0, 0, 0.24);
        // 散热格栅
        for (var i = 0; i < 6; i++) {
            bx(g, 0.5, 0.022, 0.035, matDark, 0.66, 0.76 + i * 0.08, 0.66);
        }
        rb(g, 0.75, 0.4, 0.03, 0.02, std(0xdedad0, 0.6, 0.05), 0.6, 0.98, 0.66);
        // 按钮
        sp(g, 0.055, matSteel, 0.45, 1.435, 0.05, 1, 0.25, 1);
        sp(g, 0.045, matSteel, 0.25, 1.435, 0.05, 1, 0.25, 1);
        // 支脚
        var footPos = [[-0.72, 0.42], [0.72, 0.42], [-0.72, -0.42], [0.72, -0.42]];
        for (var k = 0; k < footPos.length; k++) {
            cy(g, 0.07, 0.085, 0.3, matDark, footPos[k][0], 0.35, footPos[k][1], 0, 0, 0, 16);
        }
        return g;
    }

    function buildDrill() {
        var g = new T.Group();
        rb(g, 1.32, 0.64, 0.58, 0.16, matRed, -0.02, 1.25, 0);
        rb(g, 0.42, 1.0, 0.5, 0.14, matDark, 0.38, 0.67, 0, 0, 0, -0.1);
        rb(g, 0.82, 0.32, 0.58, 0.08, matDark, 0.42, 0.22, 0);
        rb(g, 0.3, 0.1, 0.64, 0.04, std(0x26282c, 0.5, 0.3), -0.02, 1.6, 0);
        // 夹头与钻头
        cy(g, 0.27, 0.3, 0.3, matSteel, -0.72, 1.25, 0.04, 0, 0, Math.PI / 2, 32);
        cy(g, 0.21, 0.27, 0.22, matDark, -0.95, 1.25, 0.04, 0, 0, Math.PI / 2, 32);
        cy(g, 0.07, 0.07, 0.45, matMetal, -1.22, 1.25, 0.04, 0, 0, Math.PI / 2, 16);
        cy(g, 0.055, 0.055, 0.5, matSteel, -1.62, 1.25, 0.04, 0, 0, Math.PI / 2, 16);
        cy(g, 0.055, 0.0, 0.22, matSteel, -1.95, 1.25, 0.04, 0, 0, Math.PI / 2, 16);
        // 散热孔与扳机
        for (var i = 0; i < 5; i++) {
            bx(g, 0.035, 0.3, 0.035, matDark, 0.42 + i * 0.07, 1.25, 0.3);
        }
        rb(g, 0.14, 0.28, 0.16, 0.04, std(0x60656c, 0.45, 0.5), 0.61, 1.08, 0.26);
        rb(g, 0.1, 0.2, 0.1, 0.03, matRed, 0.3, 1.78, 0);
        return g;
    }

    function buildGuitar() {
        var g = new T.Group();
        var s = new T.Shape();
        s.moveTo(0, 0);
        s.bezierCurveTo(-0.52, 0, -0.82, 0.28, -0.8, 0.62);
        s.bezierCurveTo(-0.78, 0.9, -0.54, 1.02, -0.48, 1.2);
        s.bezierCurveTo(-0.42, 1.38, -0.58, 1.5, -0.56, 1.72);
        s.bezierCurveTo(-0.54, 2.02, -0.32, 2.18, 0, 2.18);
        s.bezierCurveTo(0.32, 2.18, 0.54, 2.02, 0.56, 1.72);
        s.bezierCurveTo(0.58, 1.5, 0.42, 1.38, 0.48, 1.2);
        s.bezierCurveTo(0.54, 1.02, 0.78, 0.9, 0.8, 0.62);
        s.bezierCurveTo(0.82, 0.28, 0.52, 0, 0, 0);
        var bodyGeo = new T.ExtrudeGeometry(s, {
            depth: 0.28, bevelEnabled: true, bevelSize: 0.045, bevelThickness: 0.045,
            bevelSegments: 3, steps: 1, curveSegments: 24
        });
        bodyGeo.translate(0, 0, -0.14);
        mesh(g, bodyGeo, matWood, 0, 0.12, 0);
        // 音孔与装饰圈
        mesh(g, new T.CircleGeometry(0.18, 40), std(0x1d140d, 0.95, 0), 0, 1.28, 0.151);
        tor(g, 0.215, 0.012, std(0xd9c08b, 0.55, 0.1), 0, 1.28, 0.152);
        tor(g, 0.25, 0.008, std(0x5b3d22, 0.6, 0.05), 0, 1.28, 0.152);
        // 琴桥
        rb(g, 0.58, 0.1, 0.06, 0.025, std(0x2e1d12, 0.7, 0.03), 0, 0.55, 0.16);
        for (var p = 0; p < 6; p++) {
            sp(g, 0.015, matPaper, -0.1 + p * 0.04, 0.55, 0.195);
        }
        // 琴颈
        rb(g, 0.25, 1.42, 0.17, 0.04, std(0x4a3323, 0.65, 0.02), 0, 2.72, 0.02);
        rb(g, 0.27, 1.42, 0.035, 0.01, std(0x20150e, 0.75, 0), 0, 2.72, 0.12);
        // 品丝
        for (var f = 0; f < 7; f++) {
            bx(g, 0.25, 0.015, 0.022, matMetal, 0, 2.18 + f * 0.19, 0.142);
        }
        // 琴头
        rb(g, 0.36, 0.58, 0.13, 0.05, std(0x3c291c, 0.65, 0.02), 0, 3.66, 0.02, 0.08, 0, 0);
        for (var q = 0; q < 3; q++) {
            cy(g, 0.055, 0.055, 0.09, matMetal, -0.21, 3.5 + q * 0.16, 0.02, 0, 0, Math.PI / 2, 14);
            cy(g, 0.055, 0.055, 0.09, matMetal, 0.21, 3.5 + q * 0.16, 0.02, 0, 0, Math.PI / 2, 14);
        }
        // 六根弦
        for (var st = 0; st < 6; st++) {
            var sx = -0.1 + st * 0.04;
            rod(g, [sx, 0.62, 0.17], [sx * 0.9, 3.68, 0.13], 0.007, std(0xd8d4c8, 0.35, 0.8), 6);
        }
        g.scale.setScalar(0.74);
        return g;
    }

    function buildSwitch() {
        var g = new T.Group();
        rb(g, 1.48, 0.9, 0.12, 0.05, std(0x17191c, 0.42, 0.42), 0, 1.25, 0);
        var canvas = document.createElement('canvas');
        canvas.width = 512; canvas.height = 300;
        var ctx = canvas.getContext('2d');
        var grad = ctx.createLinearGradient(0, 0, 512, 300);
        grad.addColorStop(0, '#112a52'); grad.addColorStop(0.55, '#2455a0'); grad.addColorStop(1, '#6b3a9a');
        ctx.fillStyle = grad; ctx.fillRect(0, 0, 512, 300);
        ctx.fillStyle = 'rgba(255,255,255,.1)';
        ctx.beginPath(); ctx.arc(390, 70, 90, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = '#fff'; ctx.font = 'bold 70px Arial'; ctx.fillText('SWITCH', 36, 140);
        ctx.font = '26px Arial'; ctx.fillStyle = 'rgba(255,255,255,.75)'; ctx.fillText('PLAY ANYWHERE', 40, 190);
        var tex = new T.CanvasTexture(canvas);
        tex.encoding = T.sRGBEncoding;
        var screen = new T.MeshBasicMaterial({ map: tex });
        mesh(g, new T.PlaneGeometry(1.25, 0.73), screen, 0, 1.25, 0.066);
        rb(g, 0.36, 0.98, 0.17, 0.1, std(0x2e7df6, 0.55, 0.08), -1.02, 1.25, 0);
        rb(g, 0.36, 0.98, 0.17, 0.1, std(0xf04a4a, 0.55, 0.08), 1.02, 1.25, 0);
        rb(g, 0.03, 0.86, 0.08, 0.01, matSteel, -0.82, 1.25, 0.03);
        rb(g, 0.03, 0.86, 0.08, 0.01, matSteel, 0.82, 1.25, 0.03);
        // 摇杆与按键
        sp(g, 0.075, std(0x1b1d21, 0.5, 0.2), -1.02, 1.48, 0.1, 1, 1, 0.55);
        sp(g, 0.03, matDark, -1.13, 1.15, 0.1, 1, 1, 0.45);
        sp(g, 0.03, matDark, -1.05, 1.08, 0.1, 1, 1, 0.45);
        sp(g, 0.03, matDark, -0.97, 1.15, 0.1, 1, 1, 0.45);
        sp(g, 0.085, std(0x1b1d21, 0.5, 0.2), 1.02, 1.42, 0.1, 1, 1, 0.55);
        sp(g, 0.035, matDark, 1.12, 1.08, 0.1, 1, 1, 0.45);
        sp(g, 0.035, matDark, 0.94, 1.2, 0.1, 1, 1, 0.45);
        sp(g, 0.035, matDark, 1.06, 1.26, 0.1, 1, 1, 0.45);
        return g;
    }

    function buildLuggage() {
        var g = new T.Group();
        var bodyMat = std(0xb8c4cf, 0.5, 0.35);
        var ribMat = std(0xa5b1be, 0.5, 0.35);
        rb(g, 1.36, 1.9, 0.7, 0.18, bodyMat, 0, 1.18, 0);
        for (var i = 0; i < 5; i++) {
            rb(g, 0.08, 1.56, 0.035, 0.02, ribMat, -0.44 + i * 0.22, 1.18, 0.355);
        }
        rb(g, 1.28, 0.95, 0.05, 0.06, std(0xaab6c2, 0.65, 0.25), 0, 1.05, 0.36);
        rod(g, [-0.32, 2.1, -0.1], [-0.32, 2.62, -0.1], 0.03, matMetal, 10);
        rod(g, [0.32, 2.1, -0.1], [0.32, 2.62, -0.1], 0.03, matMetal, 10);
        rb(g, 0.86, 0.14, 0.16, 0.05, matDark, 0, 2.64, -0.1);
        var wheels = [[-0.46, 0.32], [0.46, 0.32], [-0.46, -0.3], [0.46, -0.3]];
        for (var w = 0; w < wheels.length; w++) {
            cy(g, 0.15, 0.15, 0.1, matDark, wheels[w][0], 0.16, wheels[w][1], 0, 0, Math.PI / 2, 20);
        }
        rb(g, 1.0, 0.12, 0.18, 0.05, std(0x4a4f56, 0.7, 0.2), 0, 2.15, 0);
        // 侧提手
        rb(g, 0.12, 0.06, 0.56, 0.01, matDark, 0.72, 1.35, 0);
        return g;
    }

    function buildTable() {
        var g = new T.Group();
        cy(g, 1.15, 1.15, 0.085, std(0xe9e2d5, 0.6, 0.04), 0, 1.36, 0, 0, 0, 0, 64);
        tor(g, 1.13, 0.028, std(0xb9ad99, 0.6, 0.1), 0, 1.315, 0, Math.PI / 2, 0, 0);
        cy(g, 0.085, 0.1, 1.28, matSteel, 0, 0.68, 0, 0, 0, 0, 24);
        cy(g, 0.55, 0.6, 0.065, matSteel, 0, 0.04, 0, 0, 0, 0, 40);
        var chairMat = std(0xdcd1bd, 0.85, 0);
        var frameMat = std(0x343638, 0.45, 0.5);
        var xs = [-1.18, 1.18];
        for (var i = 0; i < 2; i++) {
            var cx = xs[i];
            var ch = new T.Group();
            ch.position.set(cx, 0, 0.18);
            ch.rotation.y = i === 0 ? 0.42 : -0.42;
            rb(ch, 0.56, 0.07, 0.56, 0.03, chairMat, 0, 0.72, 0);
            rb(ch, 0.56, 0.52, 0.065, 0.03, chairMat, 0, 1.06, -0.26);
            var legPos = [[-0.23, -0.23], [0.23, -0.23], [-0.23, 0.23], [0.23, 0.23]];
            for (var l = 0; l < 4; l++) {
                rod(ch, [legPos[l][0], 0, legPos[l][1]], [legPos[l][0], 0.7, legPos[l][1]], 0.025, frameMat, 8);
            }
            g.add(ch);
        }
        return g;
    }

    function buildCart() {
        var g = new T.Group();
        var fabric = std(0x8b987e, 0.95, 0);
        var frame = matSteel;
        var polePos = [[-0.78, -0.48], [0.78, -0.48], [-0.78, 0.48], [0.78, 0.48]];
        for (var i = 0; i < polePos.length; i++) {
            rod(g, [polePos[i][0], 0.3, polePos[i][1]], [polePos[i][0], 1.5, polePos[i][1]], 0.035, frame, 10);
        }
        rb(g, 1.62, 0.72, 1.02, 0.08, fabric, 0, 0.96, 0);
        rb(g, 1.66, 0.06, 1.06, 0.02, std(0x4a4f45, 0.8, 0.1), 0, 1.33, 0);
        rb(g, 1.66, 0.06, 1.06, 0.02, std(0x4a4f45, 0.8, 0.1), 0, 0.61, 0);
        var wheels = [[-0.86, 0.36], [0.86, 0.36], [-0.86, -0.36], [0.86, -0.36]];
        for (var w = 0; w < wheels.length; w++) {
            cy(g, 0.23, 0.23, 0.1, matDark, wheels[w][0], 0.25, wheels[w][1], 0, 0, Math.PI / 2, 24);
        }
        rod(g, [-0.55, 1.45, -0.5], [-0.55, 2.32, -1.02], 0.032, frame, 10);
        rod(g, [0.55, 1.45, -0.5], [0.55, 2.32, -1.02], 0.032, frame, 10);
        rod(g, [-0.58, 2.32, -1.02], [0.58, 2.32, -1.02], 0.045, matDark, 12);
        rb(g, 0.5, 0.16, 0.16, 0.05, std(0x6b8c78, 0.9, 0), 0, 0.82, 0.55);
        return g;
    }

    function buildBook() {
        var g = new T.Group();
        var covers = [std(0x9d4e3e, 0.8, 0), std(0x2f4858, 0.8, 0), std(0xcbb58f, 0.85, 0)];
        var widths = [1.45, 1.3, 1.48];
        for (var i = 0; i < 3; i++) {
            var y = 0.5 + i * 0.21;
            var grp = new T.Group();
            grp.position.set(i === 1 ? 0.08 : -0.03, y, 0);
            grp.rotation.y = i === 1 ? -0.18 : 0.12;
            rb(grp, widths[i], 0.19, 0.98, 0.03, covers[i], 0, 0, 0);
            rb(grp, widths[i] - 0.07, 0.15, 0.92, 0.02, matPaper, 0.04, 0, 0.01);
            g.add(grp);
        }
        rb(g, 0.25, 0.03, 0.88, 0.01, std(0xdac76c, 0.7, 0.1), 0.35, 1.1, 0);
        return g;
    }

    function buildGeneric() {
        var g = new T.Group();
        rb(g, 1.55, 1.85, 1.2, 0.1, std(0xe5ddcc, 0.9, 0.02), 0, 1.1, 0);
        var canvas = document.createElement('canvas');
        canvas.width = 256; canvas.height = 256;
        var ctx = canvas.getContext('2d');
        ctx.fillStyle = '#e5ddcc'; ctx.fillRect(0, 0, 256, 256);
        ctx.fillStyle = '#2b2a26'; ctx.font = 'bold 130px Georgia'; ctx.textAlign = 'center'; ctx.fillText('易', 128, 170);
        var tex = new T.CanvasTexture(canvas);
        tex.encoding = T.sRGBEncoding;
        mesh(g, new T.PlaneGeometry(0.9, 0.9), new T.MeshBasicMaterial({ map: tex }), 0, 1.1, 0.605);
        return g;
    }

    function pickModel(title, category) {
        var t = (title || '').toLowerCase();
        if (t.indexOf('无人机') >= 0 || t.indexOf('drone') >= 0) { return buildDrone; }
        if (t.indexOf('投影') >= 0 || t.indexOf('projector') >= 0) { return buildProjector; }
        if (t.indexOf('电钻') >= 0 || t.indexOf('drill') >= 0) { return buildDrill; }
        if (t.indexOf('吉他') >= 0 || t.indexOf('guitar') >= 0) { return buildGuitar; }
        if (t.indexOf('switch') >= 0 || t.indexOf('任天堂') >= 0) { return buildSwitch; }
        if (t.indexOf('行李箱') >= 0 || t.indexOf('luggage') >= 0) { return buildLuggage; }
        if (t.indexOf('帐篷') >= 0 || t.indexOf('tent') >= 0) { return buildTent; }
        if (t.indexOf('推车') >= 0 || t.indexOf('cart') >= 0) { return buildCart; }
        if (t.indexOf('桌椅') >= 0 || t.indexOf('折叠桌') >= 0) { return buildTable; }
        if (t.indexOf('相机') >= 0 || t.indexOf('微单') >= 0 || t.indexOf('单反') >= 0 || t.indexOf('镜头') >= 0 || t.indexOf('索尼') >= 0 || t.indexOf('佳能') >= 0) { return buildCamera; }
        if (t.indexOf('西装') >= 0 || t.indexOf('正装') >= 0 || t.indexOf('礼服') >= 0) { return buildSuit; }
        var c = category || '';
        if (c.indexOf('摄影') >= 0) { return buildCamera; }
        if (c.indexOf('户外') >= 0) { return buildTent; }
        if (c.indexOf('服饰') >= 0) { return buildSuit; }
        if (c.indexOf('工具') >= 0) { return buildDrill; }
        if (c.indexOf('乐器') >= 0) { return buildGuitar; }
        if (c.indexOf('出行') >= 0) { return buildLuggage; }
        if (c.indexOf('数码') >= 0) { return buildProjector; }
        if (c.indexOf('图书') >= 0) { return buildBook; }
        return buildGeneric;
    }

    // ---------------------------------------------------------------- mount
    var builder = pickModel(host.getAttribute('data-title') || '', host.getAttribute('data-category') || '');
    var model = null;
    var modelUrl = host.getAttribute('data-model-url') || '';
    var focusY = 1.12;
    var fitDist = 7.6;
    var vHalf = T.MathUtils.degToRad(camera.fov / 2);
    var hHalf = Math.atan(Math.tan(vHalf) * (W() / H()));
    function applyCamera() {
        camera.position.set(0, focusY + 0.82, camDist);
        camera.lookAt(0, focusY, 0);
    }
    applyCamera();
    function mountModel(obj) {
        var bbox = new T.Box3().setFromObject(obj);
        var bcenter = bbox.getCenter(new T.Vector3());
        var bsize = bbox.getSize(new T.Vector3());
        obj.position.x -= bcenter.x;
        obj.position.z -= bcenter.z;
        focusY = 0.14 + bcenter.y;
        var radius = bsize.length() * 0.5;
        fitDist = Math.max(4.6, Math.min(11.5, radius / Math.tan(Math.min(vHalf, hHalf)) * 1.08));
        camDist = fitDist;
        applyCamera();
    }

    if (modelUrl) {
        // AI 从实拍图重建的 GLB：按图片内容加载，不再套用品类模型
        try {
            var loader = new T.GLTFLoader();
            loader.load(modelUrl, function (gltf) {
                var obj = gltf.scene;
                obj.traverse(function (node) {
                    if (node.isMesh) {
                        node.castShadow = true;
                        node.receiveShadow = true;
                        if (node.material) {
                            node.material.envMapIntensity = 0.55;
                            node.material.side = T.FrontSide;
                        }
                    }
                });
                model = obj;
                world.add(model);
                mountModel(model);
                needsRender = true;
            }, undefined, function (err) {
                console.warn('3D model load failed', err);
                fail();
            });
        } catch (e) {
            fail();
            return;
        }
    } else {
        try {
            model = builder();
            world.add(model);
            mountModel(model);
            needsRender = true;
        } catch (e) {
            fail();
            return;
        }
    }

    var rotY = -0.62;
    var rotX = 0.08;
    // AI 高精度模型（14 万面）默认不自动旋转，避免页面空闲时也持续占用 GPU；
    // 用户可点“自动旋转”，拖动/缩放仍即时响应。
    var auto = !IS_AI;
    var dragging = false;
    var lastX = 0;
    var lastY = 0;
    var autoBtn = document.getElementById('m3dAuto');
    var resetBtn = document.getElementById('m3dReset');
    var needsRender = true;
    var paused = false;
    var inView = true;
    var lastAutoDraw = 0;
    if (autoBtn) { autoBtn.textContent = auto ? '暂停旋转' : '自动旋转'; }
    if (window.IntersectionObserver) {
        try {
            new IntersectionObserver(function (entries) {
                inView = !!(entries[0] && entries[0].isIntersecting);
                if (inView) { clock.getDelta(); needsRender = true; }
            }, { threshold: 0.04 }).observe(stage);
        } catch (ignoreIO) { }
    }
    document.addEventListener('visibilitychange', function () {
        if (!document.hidden) { clock.getDelta(); needsRender = true; }
    });

    host.addEventListener('pointerdown', function (e) {
        dragging = true;
        lastX = e.clientX;
        lastY = e.clientY;
        try { host.setPointerCapture(e.pointerId); } catch (ignore) { }
        e.preventDefault();
    });
    host.addEventListener('pointermove', function (e) {
        if (!dragging) { return; }
        var dx = e.clientX - lastX;
        var dy = e.clientY - lastY;
        lastX = e.clientX;
        lastY = e.clientY;
        rotY += dx * 0.008;
        rotX = Math.max(-0.45, Math.min(0.6, rotX + dy * 0.005));
        needsRender = true;
    });
    host.addEventListener('pointerup', function (e) {
        dragging = false;
        try { host.releasePointerCapture(e.pointerId); } catch (ignore) { }
    });
    host.addEventListener('pointercancel', function () { dragging = false; });
    host.addEventListener('wheel', function (e) {
        e.preventDefault();
        camDist = Math.max(4.2, Math.min(13.0, camDist + e.deltaY * 0.0035));
        applyCamera();
        needsRender = true;
    }, { passive: false });

    if (autoBtn) {
        autoBtn.addEventListener('click', function () {
            auto = !auto;
            autoBtn.textContent = auto ? '暂停旋转' : '自动旋转';
            needsRender = true;
        });
    }
    if (resetBtn) {
        resetBtn.addEventListener('click', function () {
            rotY = -0.62; rotX = 0.08; camDist = fitDist;
            applyCamera();
            auto = !IS_AI;
            needsRender = true;
            if (autoBtn) { autoBtn.textContent = auto ? '暂停旋转' : '自动旋转'; }
        });
    }

    window.cr3dResize = function () {
        if (stage.hidden || !stage.clientWidth) { return; }
        renderer.setSize(W(), H());
        camera.aspect = W() / H();
        camera.updateProjectionMatrix();
        needsRender = true;
    };
    window.cr3dPause = function (p) {
        paused = !!p;
        if (!paused) { clock.getDelta(); needsRender = true; }
    };
    window.cr3d = {
        set: function (y, x, d) {
            auto = false;
            rotY = y;
            rotX = x == null ? 0.08 : x;
            if (d) {
                camDist = d;
                applyCamera();
            }
            if (autoBtn) { autoBtn.textContent = '自动旋转'; }
            needsRender = true;
            renderer.render(scene, camera);
        },
        studio: function (show) {
            floor.visible = !!show;
            ped.visible = !!show;
            pedEdge.visible = !!show;
        },
        stats: function () {
            return {
                frame: renderer.info.render.frame,
                calls: renderer.info.render.calls,
                triangles: renderer.info.render.triangles,
                auto: auto,
                paused: paused,
                inView: inView
            };
        }
    };
    if (window.ResizeObserver) {
        new ResizeObserver(function () { window.cr3dResize(); }).observe(stage);
    }
    window.addEventListener('resize', function () { window.cr3dResize(); });

    var clock = new T.Clock();
    function isVisible() {
        return inView && !paused && !document.hidden && !stage.hidden
            && !!stage.offsetParent && stage.clientWidth > 0 && stage.clientHeight > 0;
    }
    function render(now) {
        requestAnimationFrame(render);
        if (!isVisible()) { clock.getDelta(); return; }
        var dt = Math.min(clock.getDelta(), 0.05);
        if (!model) { return; }
        var animated = false;
        if (auto && !dragging) {
            rotY += dt * 0.55;
            animated = true;
            if (model.userData.blades) {
                for (var i = 0; i < model.userData.blades.length; i++) {
                    model.userData.blades[i].rotation.y += dt * (i % 2 === 0 ? 5.2 : -5.2);
                }
            }
        }
        if (animated) {
            // 高面数 AI 模型自动旋转时限制到约 30fps，降低 GPU 占用
            if (IS_AI) {
                if (now && now - lastAutoDraw < 30) { return; }
                lastAutoDraw = now || 0;
            }
            needsRender = true;
        } else if (!needsRender && !dragging) {
            return;
        }
        needsRender = false;
        world.rotation.y = rotY;
        world.rotation.x = rotX;
        renderer.render(scene, camera);
    }
    render();
})();
