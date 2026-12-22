package com.campusrent;

import java.io.File;
import java.net.ServerSocket;
import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;

public class App {

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0].trim()) : 8080;
        String docBase = args.length > 1 ? args[1] : "target/campus-rental";

        File webapp = new File(docBase);
        if (!webapp.exists()) {
            System.err.println("找不到 webapp 目录: " + webapp.getAbsolutePath());
            System.err.println("请先执行: mvn clean package war:exploded");
            System.exit(1);
        }

        if (!portFree(port)) {
            System.err.println();
            System.err.println("启动失败：端口 " + port + " 已被占用。");
            System.err.println("  很可能是之前启动的 Tomcat / IDEA 里的 Smart Tomcat 还没关。");
            System.err.println("  查看是谁占着：  netstat -ano | findstr :" + port);
            System.err.println("  结束该进程：    taskkill /PID <上面的PID> /F");
            System.err.println("  或者换个端口：  mvn exec:java -Dexec.args=8081");
            System.err.println();
            System.exit(2);
        }

        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(new File("target/tomcat").getAbsolutePath());
        tomcat.setPort(port);
        tomcat.getConnector().setURIEncoding("UTF-8");

        Context context = tomcat.addWebapp("", webapp.getAbsolutePath());
        context.setParentClassLoader(App.class.getClassLoader());
        context.setReloadable(false);

        tomcat.start();
        System.out.println("=====================================================");
        System.out.println("  校园易租 已启动");
        System.out.println("  http://127.0.0.1:" + port + "/");
        System.out.println("  演示账号：zhangwei / 123456   （管理员 admin / 123456）");
        System.out.println("  按 Ctrl+C 停止");
        System.out.println("=====================================================");
        tomcat.getServer().await();
    }

    private static boolean portFree(int port) {
        ServerSocket socket = null;
        try {
            socket = new ServerSocket(port);
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            if (socket != null) {
                try {
                    socket.close();
                } catch (Exception ignore) {

                }
            }
        }
    }
}
