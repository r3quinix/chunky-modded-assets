package org.apache.commons.math3.util;
/** Test-only stand-in for the absent Chunky runtime dependency. Never package. */
public final class FastMath {public static double pow(double a,double b){return Math.pow(a,b);}public static double sqrt(double a){return Math.sqrt(a);}public static double floor(double a){return Math.floor(a);}public static double ceil(double a){return Math.ceil(a);}public static double abs(double a){return Math.abs(a);}public static double sin(double a){return Math.sin(a);}public static double cos(double a){return Math.cos(a);}}
