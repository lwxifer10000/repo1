package ro.spotpatru;

/** Pure helpers for real sampled observations, selection and animation policy. */
final class PortfolioChartModel {
    private PortfolioChartModel(){}
    static boolean animationsAllowed(boolean batterySaver,boolean systemAnimations,boolean attached,boolean visible){
        return !batterySaver&&systemAnimations&&attached&&visible;
    }
    static int nearest(PortfolioViewData.HistoryGraph g,float fraction){
        if(g.times.length==0)return -1;
        if(!Float.isFinite(fraction))return g.times.length-1;
        float f=Math.max(0,Math.min(1,fraction));
        int lo=0,hi=g.times.length-1;
        while(lo<hi){int mid=(lo+hi)>>>1;if(g.fraction(mid)<f)lo=mid+1;else hi=mid;}
        if(lo==0)return 0;
        return f-g.fraction(lo-1)<=g.fraction(lo)-f?lo-1:lo;
    }
    static double share(double[] parts,double total,int metal){
        if(metal<0||metal>=parts.length||!Double.isFinite(total)||total<=0||!Double.isFinite(parts[metal])||parts[metal]<=0)return 0;
        return Math.max(0,Math.min(1,parts[metal]/total));
    }
    static int largest(double[] parts,double total){
        int result=-1;for(int m=0;m<parts.length;m++)if(share(parts,total,m)>0&&(result<0||parts[m]>parts[result]))result=m;return result;
    }
    static int atAngle(double[] parts,double total,double degrees){
        if(!Double.isFinite(degrees))return -1;
        double normalized=(degrees%360+360)%360,position=0;int last=-1;
        for(int m=0;m<parts.length;m++){double s=360*share(parts,total,m);if(s<=0)continue;last=m;position+=s;if(normalized<position)return m;}
        return last;
    }
    static int next(double[] parts,double total,int selected,int direction){
        if(parts.length==0)return -1;
        if(selected<0||selected>=parts.length)return largest(parts,total);
        for(int step=1;step<=parts.length;step++){int m=Math.floorMod(selected+(direction<0?-step:step),parts.length);if(share(parts,total,m)>0)return m;}
        return -1;
    }
    static double converted(double ron,double fx){
        if(!Double.isFinite(ron)||!Double.isFinite(fx)||fx<=0)return Double.NaN;
        try{return MoneyMath.multiply(ron,fx);}catch(RuntimeException e){return Double.NaN;}
    }
    static float normalized(double value,double min,double max){
        if(!Double.isFinite(value)||!Double.isFinite(min)||!Double.isFinite(max)||max<=min)return .5f;
        double range=max-min;
        // Avoid intermediate overflow on extreme but finite ranges.
        double ratio=Double.isFinite(range)?(value-min)/range:(value/2-min/2)/(max/2-min/2);
        return (float)Math.max(0,Math.min(1,ratio));
    }
}
